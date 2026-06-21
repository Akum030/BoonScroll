from fastapi import APIRouter, Depends, Query
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, func

from database import get_db
from models import Card
from schemas import TopicOut

router = APIRouter(tags=["Topics"])

UPSC_TOPICS = [
    "History",
    "Polity",
    "Geography",
    "Economy",
    "Art & Culture",
    "Environment",
    "Science & Tech",
]


@router.get("/topics", response_model=list[TopicOut])
async def list_topics(
    exam: str = Query(default="UPSC", description="Exam identifier"),
    db: AsyncSession = Depends(get_db),
):
    """List all topics for an exam with per-topic card counts."""
    result = await db.execute(
        select(Card.topic, func.count(Card.id).label("cnt"))
        .where(Card.exam == exam)
        .group_by(Card.topic)
    )
    counts = {row.topic: row.cnt for row in result}

    topics = [
        TopicOut(
            id=t.lower().replace(" ", "_").replace("&", "and"),
            name=t,
            exam=exam,
            card_count=counts.get(t, 0),
        )
        for t in UPSC_TOPICS
    ]
    return topics
