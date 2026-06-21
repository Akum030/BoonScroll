from fastapi import APIRouter

router = APIRouter(tags=["Exams"])

EXAMS = [
    {"id": "UPSC", "name": "UPSC", "emoji": "🏛️", "is_available": True},
    {"id": "SSC", "name": "SSC CGL", "emoji": "📋", "is_available": False},
    {"id": "NEET", "name": "NEET", "emoji": "🏥", "is_available": False},
    {"id": "GATE", "name": "GATE", "emoji": "⚙️", "is_available": False},
]


@router.get("/exams")
async def list_exams():
    """Return all supported exams with availability flags."""
    return EXAMS
