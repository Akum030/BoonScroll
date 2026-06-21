"""
Main ingestion pipeline for BoonScroll.

Run from the repo root:
    python -m ingestion.ingest

Or inside Docker:
    docker compose exec api python -m ingestion.ingest

What it does:
  1. Reads the configured Google Doc (public export URL by default).
  2. Chunks the text by UPSC topic.
  3. Extracts individual facts from each chunk.
  4. For each fact:
     a. Saves a 'fact' card directly.
     b. If the fact is numerical, calls Gemini to produce a 'number' card.
     c. Every 5th fact, calls Gemini to produce a 'mnemonic' card.
  5. Commits in per-chunk batches.

All Gemini calls are rate-limited to one per second to stay within free-tier
quotas. Adjust MNEMONIC_EVERY and the sleep duration as needed.
"""

import asyncio
import logging
import os
import sys

# Ensure the backend package root is on the path when running as a module
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

from config import settings
from database import AsyncSessionLocal, Base, engine
from ingestion.card_generator import generate_mnemonic, generate_number_card
from ingestion.chunker import chunk_by_topic, extract_facts
from ingestion.google_doc_reader import read_google_doc
from models import Card, CardTypeEnum

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
logger = logging.getLogger(__name__)

# Generate a mnemonic for every Nth fact (controls Gemini API usage)
MNEMONIC_EVERY = 5

# Delay between Gemini calls in seconds (free tier: ~60 RPM)
GEMINI_DELAY = 1.1


async def ingest() -> None:
    logger.info("Starting BoonScroll content ingestion...")

    # Ensure tables exist (safe to call repeatedly)
    async with engine.begin() as conn:
        await conn.run_sync(Base.metadata.create_all)

    # ── Step 1: Read Google Doc ────────────────────────────────────────────
    logger.info("Reading Google Doc: %s", settings.GOOGLE_DOC_ID)
    raw_text = await read_google_doc(
        settings.GOOGLE_DOC_ID,
        sa_json=settings.GOOGLE_SERVICE_ACCOUNT_JSON,
    )
    logger.info("Fetched %d characters from Google Doc.", len(raw_text))

    # ── Step 2: Chunk by topic ─────────────────────────────────────────────
    chunks = chunk_by_topic(raw_text)
    logger.info("Detected %d topic chunks.", len(chunks))

    cards_added = 0
    gemini_calls = 0

    async with AsyncSessionLocal() as db:
        for chunk in chunks:
            facts = extract_facts(chunk)
            logger.info("  %s: %d facts", chunk.topic, len(facts))

            for i, fact in enumerate(facts):
                # ── 1. Fact card (always) ──────────────────────────────────
                db.add(
                    Card(
                        exam="UPSC",
                        topic=fact.topic,
                        card_type=CardTypeEnum.fact,
                        front=fact.front[:300],
                        back=fact.back[:1000],
                        difficulty=1,
                        source="google_doc",
                    )
                )
                cards_added += 1

                # ── 2. Number card (numerical facts only) ──────────────────
                if fact.is_numerical:
                    await asyncio.sleep(GEMINI_DELAY)
                    nc = await generate_number_card(fact.front, fact.topic)
                    gemini_calls += 1
                    if nc:
                        db.add(
                            Card(
                                exam="UPSC",
                                topic=fact.topic,
                                card_type=CardTypeEnum.number,
                                front=nc.get("front", fact.front)[:300],
                                back=nc.get("back", fact.back)[:1000],
                                difficulty=2,
                                source="generated",
                            )
                        )
                        cards_added += 1

                # ── 3. Mnemonic card (every Nth fact) ──────────────────────
                if i % MNEMONIC_EVERY == 0:
                    await asyncio.sleep(GEMINI_DELAY)
                    mnemonic = await generate_mnemonic(fact.front, fact.topic)
                    gemini_calls += 1
                    if mnemonic:
                        db.add(
                            Card(
                                exam="UPSC",
                                topic=fact.topic,
                                card_type=CardTypeEnum.mnemonic,
                                front=f"Remember: {fact.front[:100]}",
                                back=mnemonic[:500],
                                difficulty=2,
                                source="generated",
                            )
                        )
                        cards_added += 1

            # Commit after each chunk to limit in-flight memory
            await db.commit()
            logger.info("  Committed chunk '%s'.", chunk.topic)

    logger.info(
        "Ingestion complete. %d cards added. %d Gemini API calls made.",
        cards_added,
        gemini_calls,
    )


if __name__ == "__main__":
    asyncio.run(ingest())
