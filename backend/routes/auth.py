from fastapi import APIRouter, HTTPException, Header
from pydantic import BaseModel
import firebase_admin
from firebase_admin import credentials, auth as fb_auth
from config import settings
import json
import os

router = APIRouter(tags=["Auth"])

# Initialize Firebase Admin once — idempotent (won't re-init if already done)
def _init_firebase():
    if firebase_admin._apps:
        return
    raw = settings.FIREBASE_SERVICE_ACCOUNT_JSON
    if not raw:
        raise RuntimeError("FIREBASE_SERVICE_ACCOUNT_JSON not set")
    if os.path.isfile(raw):
        cred = credentials.Certificate(raw)
    else:
        cred = credentials.Certificate(json.loads(raw))
    firebase_admin.initialize_app(cred)


class VerifyRequest(BaseModel):
    id_token: str


class UserProfile(BaseModel):
    uid: str
    phone: str | None = None
    name: str | None = None
    email: str | None = None


@router.post("/auth/verify", response_model=UserProfile)
async def verify_token(body: VerifyRequest):
    """
    Verify a Firebase ID token from the Android app.
    Returns the user profile. Called after phone/Google sign-in.
    """
    try:
        _init_firebase()
    except RuntimeError as e:
        raise HTTPException(status_code=503, detail=str(e))

    try:
        decoded = fb_auth.verify_id_token(body.id_token)
    except Exception as e:
        raise HTTPException(status_code=401, detail=f"Invalid token: {e}")

    return UserProfile(
        uid=decoded.get("uid"),
        phone=decoded.get("phone_number"),
        name=decoded.get("name"),
        email=decoded.get("email"),
    )
