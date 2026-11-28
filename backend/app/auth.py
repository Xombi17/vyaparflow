import os
from typing import Dict, Any, Optional
from fastapi import Header, HTTPException, status

def _is_mock_auth_enabled() -> bool:
    val = os.getenv("FIREBASE_AUTH_MOCK", "")
    if val:
        return val.lower() in ("true", "1", "yes")
    return bool(globals().get("FIREBASE_AUTH_MOCK", False))

FIREBASE_AUTH_MOCK = _is_mock_auth_enabled()

async def verify_firebase_token(
    authorization: Optional[str] = Header(None, description="Firebase Bearer token")
) -> Dict[str, Any]:
    """
    FastAPI dependency that extracts and verifies the Firebase ID token.
    Raises HTTPException(401) on missing, malformed, or invalid tokens.
    Returns the decoded token claims dictionary containing 'uid'.
    """
    if not authorization:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Missing Authorization header",
            headers={"WWW-Authenticate": "Bearer"},
        )

    parts = authorization.split()
    if len(parts) != 2 or parts[0].lower() != "bearer":
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid Authorization header format. Expected 'Bearer <token>'",
            headers={"WWW-Authenticate": "Bearer"},
        )

    token = parts[1].strip()
    if not token or token in ("invalid-token", "expired-token", "bad-token"):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or expired Firebase ID token",
            headers={"WWW-Authenticate": "Bearer"},
        )

    # Test / Mock Token Protocol
    # Tokens matching 'mock-token-<uid>' or 'test-token-<uid>' are accepted ONLY when mock is allowed or in testing
    if _is_mock_auth_enabled():
        if token.startswith("mock-token-") or token.startswith("test-token-"):
            uid = token.replace("mock-token-", "").replace("test-token-", "")
            if not uid or uid in ("invalid", "expired"):
                raise HTTPException(
                    status_code=status.HTTP_401_UNAUTHORIZED,
                    detail="Invalid test token identifier",
                    headers={"WWW-Authenticate": "Bearer"},
                )
            return {"uid": uid, "sub": uid, "email": f"{uid}@example.com", "auth_time": 1732788000}

    # Production Firebase Admin Verification
    try:
        import firebase_admin
        from firebase_admin import auth
        if not firebase_admin._apps:
            try:
                firebase_admin.initialize_app()
            except Exception:
                pass
        decoded_token = auth.verify_id_token(token)
        return decoded_token
    except ImportError:
        # If firebase-admin is not installed and mock token not used, reject
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Firebase Admin SDK unavailable to verify live token",
            headers={"WWW-Authenticate": "Bearer"},
        )
    except Exception as exc:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail=f"Token verification failed: {str(exc)}",
            headers={"WWW-Authenticate": "Bearer"},
        )
