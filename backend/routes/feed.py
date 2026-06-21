from fastapi import APIRouter, Depends, Query
from sqlalchemy.ext.asyncio import AsyncSession
from sqlalchemy import select, func

from database import get_db
from models import Card, CardTypeEnum
from schemas import CardOut, FeedResponse

router = APIRouter(tags=["Feed"])

PAGE_SIZE = 20


@router.get("/feed", response_model=FeedResponse)
async def get_feed(
    exam: str = Query(default="UPSC", description="Exam identifier"),
    topic: str = Query(default="History", description="Topic name"),
    type: str = Query(
        default="random",
        description="Card type filter: fact | number | mnemonic | random (all types)",
    ),
    page: int = Query(default=0, ge=0, description="Zero-based page index"),
    db: AsyncSession = Depends(get_db),
):
    """
    Paginated feed of flashcards filtered by exam, topic, and card type.

    - type=random returns all card types mixed together.
    - Results are ordered by id (insertion order) for consistency.
    """
    base_query = select(Card).where(Card.exam == exam, Card.topic == topic)

    if type != "random":
        try:
            card_type = CardTypeEnum(type)
            base_query = base_query.where(Card.card_type == card_type)
        except ValueError:
            # Unknown type string — fall back to all cards
            pass

    # Deterministic ordering
    base_query = base_query.order_by(Card.id)

    # Total count (use subquery to avoid re-running the filter)
    count_q = select(func.count()).select_from(base_query.subquery())
    count_result = await db.execute(count_q)
    total = count_result.scalar_one()

    # Paginated slice
    paginated_q = base_query.offset(page * PAGE_SIZE).limit(PAGE_SIZE)
    result = await db.execute(paginated_q)
    cards = result.scalars().all()

    return FeedResponse(
        cards=list(cards),
        total=total,
        page=page,
        has_more=(page + 1) * PAGE_SIZE < total,
    )
