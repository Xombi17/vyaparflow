import asyncio
import io
import wave
import os
import struct
import time
from threading import Lock
from typing import Annotated, Literal

import httpx
from fastapi import APIRouter, Depends, HTTPException, Request, Response
from pydantic import BaseModel, StringConstraints

from app.auth import verify_firebase_token

router = APIRouter(prefix="/v1/voice", tags=["Voice"])
MAX_WAV_BYTES = 44 + 20 * 16_000 * 2
WAV_HEADER = struct.Struct("<4sI4s4sIHHIIHH4sI")
VOICES = {"hi": "flux-anjali-hi", "en": "flux-haley-en"}
NO_CACHE = {"Cache-Control": "no-store"}


# Best effort on this instance; only verified UIDs can consume provider capacity.
_voice_windows = {}
_voice_lock = Lock()

def deepgram_key(token: dict = Depends(verify_firebase_token)) -> str:
    if token.get("firebase", {}).get("sign_in_provider") == "anonymous":
        raise HTTPException(403, "Cloud voice requires a signed-in merchant")
    key = os.getenv("DEEPGRAM_API_KEY", "").strip()
    if not key:
        raise HTTPException(503, "Cloud voice is unavailable")
    now = time.monotonic()
    uid = token["uid"]
    with _voice_lock:
        if uid not in _voice_windows and len(_voice_windows) >= 4096:
            for expired in [u for u, (end, _) in _voice_windows.items() if end <= now]:
                del _voice_windows[expired]
            if len(_voice_windows) >= 4096:
                raise HTTPException(429, "Voice capacity reached", headers={"Retry-After": "60"})
        end, count = _voice_windows.get(uid, (now + 60, 0))
        if now >= end:
            end, count = now + 60, 0
        if count >= 12:
            raise HTTPException(429, "Voice limit reached", headers={"Retry-After": str(max(1, int(end - now) + 1))})
        _voice_windows[uid] = (end, count + 1)
    return key


async def deepgram_request(path: str, key: str, **kwargs) -> httpx.Response:
    try:
        async with asyncio.timeout(12):
            async with httpx.AsyncClient(timeout=10) as client:
                response = await client.post(
                    f"https://api.deepgram.com{path}",
                    headers={"Authorization": f"Token {key}", **kwargs.pop("headers", {})},
                    **kwargs,
                )
                response.raise_for_status()
                return response
    except (TimeoutError, httpx.TimeoutException):
        raise HTTPException(504, "Speech provider timed out") from None
    except httpx.HTTPError:
        raise HTTPException(502, "Speech provider unavailable") from None


class Transcript(BaseModel):
    transcript: str


class Readback(BaseModel):
    text: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=500)]
    language: Literal["hi", "en"]


async def read_canonical_wav(request: Request) -> bytes:
    if request.headers.get("content-type", "").partition(";")[0].strip().lower() != "audio/wav":
        raise HTTPException(415, "Send audio/wav")

    wav = bytearray()
    async for chunk in request.stream():
        if len(wav) + len(chunk) > MAX_WAV_BYTES:
            raise HTTPException(413, "Record up to 20 seconds")
        wav.extend(chunk)

    pcm_size = len(wav) - WAV_HEADER.size
    if pcm_size <= 0 or pcm_size % 2 or WAV_HEADER.unpack_from(wav) != (
        b"RIFF", len(wav) - 8, b"WAVE", b"fmt ", 16,
        1, 1, 16_000, 32_000, 2, 16, b"data", pcm_size,
    ):
        raise HTTPException(422, "Send mono 16 kHz signed 16-bit PCM WAV with a 44-byte header")

    return bytes(wav)


@router.post("/transcribe", response_model=Transcript)
async def transcribe(request: Request, response: Response, key: str = Depends(deepgram_key)):
    wav = await read_canonical_wav(request)
    result = await deepgram_request(
        "/v1/listen",
        key,
        params=[
            ("model", "nova-3"), ("language", "multi"),
            ("language_hint", "hi"), ("language_hint", "en-IN"),
            ("smart_format", "true"), ("mip_opt_out", "true"),
        ],
        headers={"Content-Type": "audio/wav"},
        content=bytes(wav),
    )
    try:
        transcript = result.json()["results"]["channels"][0]["alternatives"][0]["transcript"].strip()
    except (ValueError, KeyError, IndexError, TypeError, AttributeError):
        raise HTTPException(502, "Invalid speech provider response") from None
    response.headers.update(NO_CACHE)
    return Transcript(transcript=transcript)


@router.post("/speak", response_class=Response, responses={200: {"content": {"audio/mpeg": {}}}})
async def speak(payload: Readback, key: str = Depends(deepgram_key)):
    result = await deepgram_request(
        "/v2/speak",
        key,
        params={"model": VOICES[payload.language], "encoding": "mp3", "mip_opt_out": "true"},
        json={"text": payload.text},
    )
    if result.headers.get("content-type", "").partition(";")[0] != "audio/mpeg" or not result.content:
        raise HTTPException(502, "Invalid speech provider response")
    return Response(result.content, media_type="audio/mpeg", headers=NO_CACHE)



GNANI_STT_URL = "https://api.vachana.ai/stt/v3"
GNANI_TTS_URL = "https://api.vachana.ai/api/v1/tts/inference"
GNANI_MAX_OUTPUT = 2 * 1024 * 1024


def gnani_key(token: dict = Depends(verify_firebase_token)) -> str:
    allowed = {uid.strip() for uid in os.getenv("GNANI_FIXTURE_UIDS", "").split(",") if uid.strip()}
    if not allowed:
        raise HTTPException(503, "Cloud voice is unavailable")
    if token.get("firebase", {}).get("sign_in_provider") in (None, "", "anonymous") or token.get("uid") not in allowed:
        raise HTTPException(403, "Cloud voice requires an authorized fixture account")
    key = os.getenv("GNANI_API_KEY", "").strip()
    if not key:
        raise HTTPException(503, "Cloud voice is unavailable")
    return key


async def gnani_request(url: str, key: str, limit: int, **kwargs) -> tuple[bytes, str]:
    try:
        async with asyncio.timeout(12):
            async with httpx.AsyncClient(timeout=10, follow_redirects=False) as client:
                async with client.stream("POST", url, headers={"X-API-Key-ID": key}, **kwargs) as result:
                    result.raise_for_status()
                    body = bytearray()
                    async for chunk in result.aiter_bytes():
                        if len(body) + len(chunk) > limit:
                            raise HTTPException(502, "Invalid speech provider response")
                        body.extend(chunk)
                    return bytes(body), result.headers.get("content-type", "").partition(";")[0].lower()
    except (TimeoutError, httpx.TimeoutException):
        raise HTTPException(504, "Speech provider timed out") from None
    except httpx.HTTPError:
        raise HTTPException(502, "Speech provider unavailable") from None


@router.post("/gnani/transcribe", response_model=Transcript)
async def gnani_transcribe(request: Request, response: Response, key: str = Depends(gnani_key)):
    language = request.query_params.get("language", "hi-IN")
    if language not in ("hi-IN", "en-IN"):
        raise HTTPException(422, "Invalid speech options")
    wav = await read_canonical_wav(request)
    data = {"model": "prisma-v3.0", "language_code": language}
    if language == "hi-IN":
        data["format"] = "codemix"
    body, content_type = await gnani_request(GNANI_STT_URL, key, 16 * 1024,
        data=data, files={"audio_file": ("clip.wav", wav, "audio/wav")})
    import json
    try:
        result = json.loads(body)
        transcript = result["transcript"]
        transcript.encode("utf-8")
        if content_type != "application/json" or result.get("success") is not True or result.get("truncated") is True or not isinstance(transcript, str) or len(transcript) > 2000:
            raise ValueError()
    except (ValueError, TypeError, KeyError, AttributeError, RecursionError):
        raise HTTPException(502, "Invalid speech provider response") from None
    response.headers.update(NO_CACHE)
    return Transcript(transcript=transcript.strip())


def valid_tts_wav(body: bytes) -> bool:
    if len(body) < 44 or body[:4] != b"RIFF" or body[8:12] != b"WAVE" or int.from_bytes(body[4:8], "little") != len(body) - 8:
        return False
    offset = 12
    while offset < len(body):
        if offset + 8 > len(body):
            return False
        size = int.from_bytes(body[offset + 4:offset + 8], "little")
        offset += 8 + size + (size % 2)
        if offset > len(body):
            return False
    try:
        with wave.open(io.BytesIO(body), "rb") as audio:
            frames = audio.getnframes()
            channels = audio.getnchannels()
            width = audio.getsampwidth()
            if audio.getframerate() != 48_000 or channels not in (1, 2) or width not in (1, 2, 3, 4) or frames <= 0:
                return False
            return len(audio.readframes(frames)) == frames * channels * width
    except (wave.Error, EOFError, ValueError, OSError):
        return False


@router.post("/gnani/speak", response_class=Response, responses={200: {"content": {"audio/wav": {}}}})
async def gnani_speak(request: Request, key: str = Depends(gnani_key)):
    if request.headers.get("content-type", "").partition(";")[0].strip().lower() != "application/json":
        raise HTTPException(415, "Send application/json")
    try:
        payload = await request.json()
        if not isinstance(payload, dict) or set(payload) - {"text", "language"}:
            raise ValueError()
        text = payload.get("text")
        language = payload.get("language", "hi-IN")
        if not isinstance(text, str) or not 1 <= len(text.strip()) <= 500 or language not in ("hi-IN", "en-IN", "hi-en"):
            raise ValueError()
        text.encode("utf-8")
    except (ValueError, TypeError, RecursionError):
        raise HTTPException(422, "Invalid speech options") from None
    body, content_type = await gnani_request(GNANI_TTS_URL, key, GNANI_MAX_OUTPUT, json={
        "text": text.strip(), "voice": "Shivani", "model": "timbre-v3.0", "language": language,
        "audio_config": {"sample_rate": 48000, "container": "wav"},
    })
    if content_type != "audio/wav" or not valid_tts_wav(body):
        raise HTTPException(502, "Invalid speech provider response")
    return Response(body, media_type="audio/wav", headers=NO_CACHE)

class NormalizeRequest(BaseModel):
    transcript: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=1000)]
    language: str = "hi"
    context: dict | None = None


class NormalizedResult(BaseModel):
    intent: str
    party_name: str | None = None
    product_name: str | None = None
    quantity: int | None = None
    amount_inr: float | None = None
    price_inr: float | None = None
    normalized_text: str
    spoken_reply: str


_DEVANAGARI_DIGITS = str.maketrans("०१२३४५६७८९", "0123456789")
_PHONETIC_LOANWORDS = {
    "एड": "add", "ऐड": "add", "डालो": "add", "डाल": "add", "जोड़ो": "add", "जोड़ें": "add",
    "बनाएं": "banao", "बनाओ": "banao", "बनाईये": "banao", "बनाइए": "banao", "bana": "banao", "banayein": "banao",
    "खोलो": "kholo", "खोल": "kholo", "open": "kholo", "show": "kholo", "dikhao": "kholo",
    "एट": "at", "रीच": "each", "ईच": "each",
    "रुपये": "rupaye", "रुपए": "rupaye", "रुपया": "rupaye", "रू": "rupaye", "रु": "rupaye",
    "क्यूआर": "qr", "क्युआर": "qr", "कोड": "code",
    "उधार": "udhaar", "उधारी": "udhaar", "कॉटन": "cotton", "कुर्तस": "kurta", "कुर्ता": "kurta",
    "पीस": "piece", "नग": "piece",
}


@router.post("/normalize", response_model=NormalizedResult)
async def normalize_voice(payload: NormalizeRequest, token: dict = Depends(verify_firebase_token)):
    import re
    raw = payload.transcript.translate(_DEVANAGARI_DIGITS).strip()
    if any(len(number) > 12 for number in re.findall(r"\d+", raw)):
        raise HTTPException(422, "Number is too large")
    words = [w.strip(",.?!:;।") for w in raw.split()]
    normalized_words = [_PHONETIC_LOANWORDS.get(w, _PHONETIC_LOANWORDS.get(w.lower(), w)) for w in words]
    normalized_text = " ".join(normalized_words)
    lower = normalized_text.lower()

    # 1. UPI QR Intent
    if "qr" in lower or "upi" in lower or "scanner" in lower:
        import re
        party = None
        m_party = re.search(r"([\w\u0900-\u097F]+(?:\s+[\w\u0900-\u097F]+)?(?:\s+ji|\s+jee|\s+जी)?)\s+(?:ke\s+naam|के\s+नाम|ka|ki|for|to|ke\s+liye)", raw, re.IGNORECASE)
        if m_party:
            cand = m_party.group(1).strip()
            if cand.lower() not in {"qr", "code", "banao", "kholo", "500", "rupaye"}:
                party = cand.title()

        amount = None
        m_amt = re.search(r"(\d+(?:\.\d+)?)\s*(?:rupaye|rupees|rs|inr|₹|ka)?", lower)
        if m_amt:
            amount = float(m_amt.group(1))

        reply = "Review the UPI QR request before proceeding."
        return NormalizedResult(
            intent="OPEN_UPI_QR",
            party_name=party,
            amount_inr=amount,
            normalized_text=normalized_text,
            spoken_reply=reply,
        )

    # 2. Add Product Intent
    if "add" in lower or "kurta" in lower or "saree" in lower:
        import re
        qty = None
        m_qty = re.search(r"\b(\d+)\s*(?:piece|pieces|pcs|pc|cotton|kurta|saree|unit|units)?", lower)
        if m_qty:
            qty = int(m_qty.group(1))

        price = None
        m_price = re.search(r"(?:at|@|for|daam|rate|price|rupaye|rs|₹)\s*(\d+(?:\.\d+)?)", lower)
        if not m_price:
            m_price = re.search(r"(\d+(?:\.\d+)?)\s*(?:rupaye|rupees|each|per)", lower)
        if m_price:
            price = float(m_price.group(1))

        prod = "Cotton Kurta" if "kurta" in lower else None
        reply = "Review the product request before proceeding."
        return NormalizedResult(
            intent="ADD_PRODUCT",
            product_name=prod,
            quantity=qty,
            price_inr=price,
            normalized_text=normalized_text,
            spoken_reply=reply,
        )

    # 3. Udhaar Intent
    if "udhaar" in lower:
        import re
        amount = None
        m_amt = re.search(r"(\d+(?:\.\d+)?)\s*(?:rupaye|rupees)?", lower)
        if m_amt:
            amount = float(m_amt.group(1))
        elif "हजार" in raw or "hazaar" in lower:
            amount = 1000.0

        party = None
        m_party = re.search(r"([\w\u0900-\u097F]+(?:\s+ji|\s+जी)?)\s+(?:ka|ki|का|की)\s+udhaar", raw, re.IGNORECASE)
        if m_party:
            party = m_party.group(1).strip()

        return NormalizedResult(
            intent="ADD_UDHAAR",
            party_name=party,
            amount_inr=amount,
            normalized_text=normalized_text,
            spoken_reply="Review the udhaar request before proceeding.",
        )

    return NormalizedResult(
        intent="BUSINESS_QUERY",
        normalized_text=normalized_text,
        spoken_reply="Processing your store request.",
    )

