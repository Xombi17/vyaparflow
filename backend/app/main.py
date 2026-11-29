from fastapi import FastAPI, Depends, status
from fastapi.middleware.cors import CORSMiddleware
from typing import Dict, Any

from app.models import (
    HealthResponse,
    OverviewResponse,
    ProfileUpdateRequest,
    MerchantProfile,
    CatalogRow,
)
from app.auth import verify_firebase_token
from app.firestore import get_store
from app.voice import router as voice_router
from app.security import SecurityHeadersMiddleware, RateLimiterMiddleware, JsonBodyLimit

app = FastAPI(
    title="VyaparFlow API",
    description="Authenticated backend service for VyaparFlow merchant operating system",
    version="0.1.0",
)
app.include_router(voice_router)

# Security headers & Rate limiting middlewares
app.add_middleware(JsonBodyLimit)
app.add_middleware(SecurityHeadersMiddleware)
app.add_middleware(RateLimiterMiddleware, max_requests=100, window_seconds=60)

# CORS configuration for Next.js frontend (including local LAN IPs for mobile device testing)
app.add_middleware(
    CORSMiddleware,
    allow_origins=["https://vyaparflow-frontend.vercel.app"],
    allow_origin_regex=r"^https?://(localhost|127\.0\.0\.1|192\.168\.\d+\.\d+|10\.\d+\.\d+\.\d+|172\.(1[6-9]|2\d|3[0-1])\.\d+\.\d+)(:[0-9]+)?$",
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/healthz", response_model=HealthResponse, tags=["Health"])
async def health_check():
    """Health check endpoint for container probes and load balancers."""
    return HealthResponse(
        status="ok",
        service="vyaparflow-api",
        version="0.1.0",
    )


@app.get("/v1/overview", response_model=OverviewResponse, tags=["Merchant"])
def get_merchant_overview(
    token: Dict[str, Any] = Depends(verify_firebase_token)
):
    """
    Returns merchant overview including shop profile summary and newest 50 catalog items.
    Access is strictly scoped to the verified caller's Firebase UID.
    """
    uid = token["uid"]
    store = get_store()
    profile = store.get_profile(uid)
    products_raw = store.get_catalog(uid, limit=50)

    catalog_rows = [
        CatalogRow(
            id=item["id"],
            nameEnglish=item.get("nameEnglish", ""),
            nameRegional=item.get("nameRegional", ""),
            priceInr=float(item.get("priceInr", 0.0)),
            stockQty=int(item.get("stockQty", 0)),
            category=item.get("category", "Retail"),
            unit=item.get("unit", "pcs"),
            createdAt=item.get("createdAt"),
        )
        for item in products_raw
    ]

    return OverviewResponse(
        uid=uid,
        shopName=profile.get("shopName") if profile else None,
        ownerName=profile.get("ownerName") if profile else None,
        onboardingCompleted=profile.get("onboardingCompleted", False) if profile else False,
        catalog=catalog_rows,
    )


@app.put("/v1/profile", response_model=MerchantProfile, tags=["Merchant"])
def update_merchant_profile(
    payload: ProfileUpdateRequest,
    token: Dict[str, Any] = Depends(verify_firebase_token),
):
    """
    Creates or updates the authenticated merchant's profile at /users/{uid}.
    Validates field constraints (lengths, non-empty, allowed dialects) and rejects
    invalid input with HTTP 422.
    """
    uid = token["uid"]
    store = get_store()
    updated = store.upsert_profile(uid, payload.model_dump())
    return MerchantProfile(**updated)
