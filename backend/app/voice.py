import asyncio
import os
import struct
from typing import Literal

import httpx
from fastapi import APIRouter, Depends, HTTPException, Request, Response
from pydantic import BaseModel, StringConstraints
from typing import Annotated

from app.auth import verify_firebase_token

router = APIRouter(prefix="/v1/voice", tags=["Voice"])
MAX_WAV_BYTES = 44 + 20 * 16_000 * 2
WAV_HEADER = struct.Struct("<4sI4s4sIHHIIHH4sI")
VOICES = {"hi": "flux-anjali-hi", "en": "flux-haley-en"}
NO_CACHE = {"Cache-Control": "no-store"}


def deepgram_key(token: dict = Depends(verify_firebase_token)) -> str:
    if token.get("firebase", {}).get("sign_in_provider") == "anonymous":
        raise HTTPException(403, "Cloud voice requires a signed-in merchant")
    key = os.getenv("DEEPGRAM_API_KEY", "").strip()
    if not key:
        raise HTTPException(503, "Cloud voice is unavailable")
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


@router.post("/transcribe", response_model=Transcript)
async def transcribe(request: Request, response: Response, key: str = Depends(deepgram_key)):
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
