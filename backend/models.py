from sqlalchemy import Column, Integer, String, Text, DateTime, Enum as SQLEnum
from sqlalchemy.sql import func
import enum

from database import Base


class CardTypeEnum(str, enum.Enum):
    fact = "fact"
    number = "number"
    mnemonic = "mnemonic"
    random = "random"


class Card(Base):
    __tablename__ = "cards"

    id = Column(Integer, primary_key=True)
    exam = Column(String(50), index=True)           # e.g. "UPSC"
    topic = Column(String(100), index=True)          # e.g. "History"
    card_type = Column(SQLEnum(CardTypeEnum), index=True)
    front = Column(Text, nullable=False)             # question / prompt shown to user
    back = Column(Text, nullable=False)              # answer / full content revealed
    difficulty = Column(Integer, default=1)          # 1 = easy, 2 = medium, 3 = hard
    source = Column(String(50), default="google_doc")  # "google_doc" | "generated"
    created_at = Column(DateTime(timezone=True), server_default=func.now())
