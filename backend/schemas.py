from pydantic import BaseModel

from models import CardTypeEnum


class CardOut(BaseModel):
    id: int
    exam: str
    topic: str
    card_type: CardTypeEnum
    front: str
    back: str
    difficulty: int
    source: str

    class Config:
        from_attributes = True


class TopicOut(BaseModel):
    id: str
    name: str
    exam: str
    card_count: int


class FeedResponse(BaseModel):
    cards: list[CardOut]
    total: int
    page: int
    has_more: bool
