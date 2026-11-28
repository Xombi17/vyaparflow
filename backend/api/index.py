import sys
import os
from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

app = FastAPI()

@app.api_route("/{full_path:path}", methods=["GET", "POST", "PUT", "DELETE", "OPTIONS", "HEAD"])
async def catch_all(request: Request, full_path: str = ""):
    return {
        "full_path": full_path,
        "scope_path": request.scope.get("path"),
        "headers": {k.decode("latin1"): v.decode("latin1") for k, v in request.scope.get("headers", [])}
    }
