"""
Uses Gemini to generate enriched card variants from raw facts:

- Mnemonic cards: memorable tricks (acronyms, associations, visual hooks)
  generated for ANY fact to improve retention.
- Number cards: reformatted Q&A pairs that specifically test the date/figure
  embedded in a numerical fact.

Both functions are async-safe. They call the Gemini API synchronously via the
google-generativeai SDK (which does not expose an async interface), so they
should be called from an async context with asyncio.to_thread() if concurrency
is required at scale.
"""

import asyncio
import json
import logging

import google.generativeai as genai

from config import settings

logger = logging.getLogger(__name__)

# Configure Gemini once at module load
genai.configure(api_key=settings.GEMINI_API_KEY)
_model = genai.GenerativeModel("gemini-1.5-flash")

# ── Prompts ────────────────────────────────────────────────────────────────

_MNEMONIC_PROMPT = """\
You are a UPSC exam coach who specialises in memory techniques.

Given the fact below, create a short, memorable mnemonic or memory trick that \
will help a student recall it during an exam.

Fact: {fact}
Topic: {topic}

Rules:
- If the fact is a list or sequence, create an acronym (e.g. HOMES for Great Lakes).
- If it contains a date or number, link it to something vivid or rhyming.
- For any other fact, use an association, story image, or keyword hook.
- Keep the mnemonic to 1–2 sentences maximum.
- Output ONLY the mnemonic text — no preamble, no explanation.

Mnemonic:"""

_NUMBER_PROMPT = """\
You are a UPSC exam coach. Reformat the numerical fact below as a concise \
flashcard that specifically tests the number or date.

Fact: {fact}
Topic: {topic}

Rules:
- front: a question that directly asks for the number/date \
(e.g. "In which year was X established?").
- back: the number/date + a brief phrase for context \
(e.g. "1956 — States Reorganisation Act").
- Both front and back must be under 120 characters.
- Output ONLY valid JSON with exactly two keys: "front" and "back". \
No markdown fences, no extra fields.

JSON:"""


# ── Helpers ────────────────────────────────────────────────────────────────

def _call_gemini(prompt: str) -> str:
    """Synchronous Gemini call. Returns raw response text."""
    response = _model.generate_content(prompt)
    return response.text.strip()


# ── Public API ─────────────────────────────────────────────────────────────

async def generate_mnemonic(fact: str, topic: str) -> str | None:
    """
    Generate a mnemonic for the given fact.

    Returns the mnemonic string or None if generation fails.
    """
    prompt = _MNEMONIC_PROMPT.format(fact=fact, topic=topic)
    try:
        text = await asyncio.to_thread(_call_gemini, prompt)
        return text if text else None
    except Exception as exc:
        logger.warning("Mnemonic generation failed for fact=%r: %s", fact[:60], exc)
        return None


async def generate_number_card(fact: str, topic: str) -> dict | None:
    """
    Generate a structured number/date flashcard for a numerical fact.

    Returns a dict with keys 'front' and 'back', or None if generation fails.
    """
    prompt = _NUMBER_PROMPT.format(fact=fact, topic=topic)
    try:
        raw = await asyncio.to_thread(_call_gemini, prompt)
        # Strip accidental markdown code fences
        cleaned = raw.replace("```json", "").replace("```", "").strip()
        data = json.loads(cleaned)
        if "front" in data and "back" in data:
            return data
        logger.warning("Unexpected JSON shape from Gemini: %s", data)
        return None
    except json.JSONDecodeError as exc:
        logger.warning("JSON parse error for number card (fact=%r): %s", fact[:60], exc)
        return None
    except Exception as exc:
        logger.warning("Number card generation failed for fact=%r: %s", fact[:60], exc)
        return None
