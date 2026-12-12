import time
from typing import Dict, Tuple
from starlette.middleware.base import BaseHTTPMiddleware
from starlette.requests import Request
from starlette.responses import JSONResponse, Response


class SecurityHeadersMiddleware(BaseHTTPMiddleware):
    """
    Injects OWASP-recommended security headers on all API responses
    to prevent MIME-sniffing, clickjacking, and cross-site leaks.
    """

    async def dispatch(self, request: Request, call_next) -> Response:
        response = await call_next(request)
        response.headers["X-Content-Type-Options"] = "nosniff"
        response.headers["X-Frame-Options"] = "DENY"
        response.headers["X-XSS-Protection"] = "1; mode=block"
        response.headers["Referrer-Policy"] = "strict-origin-when-cross-origin"
        response.headers["Strict-Transport-Security"] = "max-age=31536000; includeSubDomains"
        response.headers["Content-Security-Policy"] = "default-src 'none'; frame-ancestors 'none'"
        if request.url.path.startswith("/v1/"):
            response.headers.setdefault("Cache-Control", "private, no-store")
        # Remove server identity fingerprint
        if "server" in response.headers:
            del response.headers["server"]
        return response


class RateLimiterMiddleware(BaseHTTPMiddleware):
    """
    Sliding window in-memory rate limiter per client IP.
    Best-effort per-process protection only; not a shared quota.
    - Default: 60 requests per 60 seconds per IP
    - Excludes health check (/healthz) from rate limits to allow monitoring probes.
    """

    def __init__(self, app, max_requests: int = 60, window_seconds: int = 60):
        super().__init__(app)
        self.max_requests = max_requests
        self.window_seconds = window_seconds
        # key: client_ip, value: list of timestamps
        self.clients: Dict[str, list] = {}

    def _cleanup_and_check(self, client_ip: str, now: float) -> Tuple[bool, int, int]:
        cutoff = now - self.window_seconds
        if client_ip not in self.clients and len(self.clients) >= 10000:
            self.clients = {ip: ts for ip, ts in self.clients.items() if ts[-1] > cutoff}
            if len(self.clients) >= 10000:
                return False, 0, self.window_seconds
        timestamps = self.clients.get(client_ip, [])
        # filter out expired timestamps
        valid_timestamps = [t for t in timestamps if t > cutoff]
        
        remaining = max(0, self.max_requests - len(valid_timestamps) - 1)
        
        if len(valid_timestamps) >= self.max_requests:
            self.clients[client_ip] = valid_timestamps
            return False, 0, int(valid_timestamps[0] + self.window_seconds - now)
        
        valid_timestamps.append(now)
        self.clients[client_ip] = valid_timestamps
        return True, remaining, self.window_seconds

    async def dispatch(self, request: Request, call_next) -> Response:
        # Don't rate limit health checks
        if request.url.path == "/healthz":
            return await call_next(request)

        # Per-process only; enforce shared quotas at a trusted gateway.
        client_ip = request.client.host if request.client else "unknown"
        now = time.monotonic()
        allowed, remaining, reset_in = self._cleanup_and_check(client_ip, now)

        if not allowed:
            return JSONResponse(
                status_code=429,
                content={
                    "detail": "Rate limit exceeded. Please wait before retrying.",
                    "error": "too_many_requests",
                    "retry_after_seconds": max(1, reset_in),
                },
                headers={
                    "Retry-After": str(max(1, reset_in)),
                    "X-RateLimit-Limit": str(self.max_requests),
                    "X-RateLimit-Remaining": "0",
                },
            )

        response = await call_next(request)
        response.headers["X-RateLimit-Limit"] = str(self.max_requests)
        response.headers["X-RateLimit-Remaining"] = str(remaining)
        return response


class JsonBodyLimit:
    """Bound bytes before FastAPI parses JSON, including chunked bodies with no length header."""
    def __init__(self, app):
        self.app = app

    async def __call__(self, scope, receive, send):
        if scope['type'] != 'http' or scope['method'] not in ('POST', 'PUT') or scope['path'] == '/v1/voice/transcribe':
            return await self.app(scope, receive, send)
        body = bytearray()
        while True:
            event = await receive()
            if event['type'] == 'http.disconnect':
                return
            chunk = event.get('body', b'')
            if len(body) + len(chunk) > (44 + 20 * 16_000 * 2 if scope['path'] == '/v1/voice/gnani/transcribe' else 64 * 1024):
                return await JSONResponse({'detail': 'Request body too large'}, status_code=413)(scope, receive, send)
            body.extend(chunk)
            if not event.get('more_body'):
                break
        sent = False
        async def replay():
            nonlocal sent
            if sent:
                return await receive()
            sent = True
            return {'type': 'http.request', 'body': bytes(body), 'more_body': False}
        return await self.app(scope, replay, send)
