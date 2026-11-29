from typing import List, Optional
from pydantic import BaseModel, ConfigDict, Field, field_validator

ALLOWED_DIALECTS = {
    "hi-IN", "mr-IN", "ta-IN", "en-IN",
    "Hinglish (hi-IN / en-IN)",
    "Hindi (hi-IN)",
    "Marathi (mr-IN)",
    "Tamil (ta-IN)",
    "English (en-IN)",
}

class ProfileUpdateRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    shopName: str = Field(..., max_length=80, description="Shop name up to 80 characters")
    ownerName: str = Field(..., max_length=80, description="Owner name up to 80 characters")
    city: str = Field(..., max_length=60, description="City up to 60 characters")
    preferredDialect: str = Field(..., description="Selected voice/interface dialect")

    @field_validator("shopName", "ownerName", "city")
    @classmethod
    def validate_non_empty_stripped(cls, v: str) -> str:
        s = v.strip()
        if not s:
            raise ValueError("Field cannot be empty or purely whitespace")
        return s

    @field_validator("preferredDialect")
    @classmethod
    def validate_dialect(cls, v: str) -> str:
        s = v.strip()
        if s not in ALLOWED_DIALECTS:
            raise ValueError(f"Invalid preferredDialect: '{s}'. Must be one of {sorted(ALLOWED_DIALECTS)}")
        return s


class MerchantProfile(BaseModel):
    uid: str
    shopName: str
    ownerName: str
    city: str
    category: str = "Retail / General"
    preferredDialect: str
    onboardingCompleted: bool = True
    walkthroughCompleted: bool = False
    publishToOndc: bool = False
    publishToWhatsApp: bool = False
    createdAt: str
    updatedAt: str


class CatalogRow(BaseModel):
    id: str
    nameEnglish: str
    nameRegional: str
    priceInr: float
    stockQty: int
    category: Optional[str] = "Retail"
    unit: Optional[str] = "pcs"
    createdAt: Optional[str] = None


class OverviewResponse(BaseModel):
    uid: str
    shopName: Optional[str] = None
    ownerName: Optional[str] = None
    onboardingCompleted: bool = False
    catalog: List[CatalogRow] = Field(default_factory=list)


class HealthResponse(BaseModel):
    status: str
    service: str
    version: str
