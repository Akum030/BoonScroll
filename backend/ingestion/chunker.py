"""
Chunks Google Doc UPSC content into topic-based groups.

The doc is expected to use section headers that contain topic keywords or emoji
markers. Individual fact lines are extracted from each chunk and classified as
numerical (contains dates / numbers) or textual.

Chunking strategy:
  - Iterate lines top-to-bottom.
  - A short line (< 60 chars) that scores >= 1 on any topic's keyword list
    signals a topic boundary → flush the current chunk and start a new one.
  - All remaining lines accumulate in the current chunk.
"""

import re
from dataclasses import dataclass, field

# ── Topic keyword/emoji map ────────────────────────────────────────────────
TOPIC_MARKERS: dict[str, list[str]] = {
    "History": [
        "history", "histor", "ancient", "medieval", "modern", "british",
        "freedom", "mughal", "maurya", "gupta", "harappa", "indus",
        "revolt", "1857", "🦍", "🏺",
    ],
    "Polity": [
        "polity", "constitution", "parliament", "article", "amendment",
        "supreme court", "judiciary", "💂", "preamble", "fundamental",
        "directive", "writ", "lok sabha", "rajya sabha",
    ],
    "Geography": [
        "geography", "climate", "river", "mountain", "plateau", "island",
        "ocean", "🗺️", "soil", "forest", "monsoon", "delta", "bay",
    ],
    "Economy": [
        "economy", "economic", "gdp", "inflation", "banking", "finance",
        "trade", "budget", "monetary", "fiscal", "💰", "rbi", "sebi",
    ],
    "Art & Culture": [
        "art", "culture", "dance", "music", "painting", "architecture",
        "festival", "🎨", "temple", "cave", "classical", "folk",
    ],
    "Environment": [
        "environment", "ecology", "biodiversity", "climate change",
        "wildlife", "national park", "🌿", "tiger reserve", "wetland",
    ],
    "Science & Tech": [
        "science", "technology", "space", "isro", "nuclear", "biotech",
        "🔬", "satellite", "missile", "genome", "artificial intelligence",
    ],
}

# Pre-compute flattened (marker, topic) pairs for fast scanning
_MARKER_TOPIC: list[tuple[str, str]] = [
    (marker, topic)
    for topic, markers in TOPIC_MARKERS.items()
    for marker in markers
]

# Regex: detects lines that are likely numerical (years, percentages, quantities)
_NUMBER_RE = re.compile(r"\b\d{2,}|\bBC\b|\bAD\b|\b\d+\s*%", re.IGNORECASE)


@dataclass
class Chunk:
    topic: str
    lines: list[str] = field(default_factory=list)

    @property
    def text(self) -> str:
        return "\n".join(self.lines)


@dataclass
class Fact:
    topic: str
    front: str       # short prompt (first 200 chars of the line)
    back: str        # full line text
    is_numerical: bool


def _score_line(text: str) -> dict[str, int]:
    """Return a per-topic keyword hit count for a line of text."""
    lower = text.lower()
    scores: dict[str, int] = {t: 0 for t in TOPIC_MARKERS}
    for marker, topic in _MARKER_TOPIC:
        if marker in lower:
            scores[topic] += 1
    return scores


def _detect_topic(text: str) -> str:
    """Return the best-matching topic for a header line."""
    scores = _score_line(text)
    best_topic = max(scores, key=scores.get)  # type: ignore[arg-type]
    return best_topic if scores[best_topic] > 0 else "History"


def _is_header(line: str) -> bool:
    """
    A line is treated as a topic-boundary header if it is short AND scores
    at least 1 keyword hit.
    """
    if len(line) >= 60:
        return False
    scores = _score_line(line)
    return max(scores.values()) >= 1


def chunk_by_topic(raw_text: str) -> list[Chunk]:
    """
    Split the document into topic-labelled Chunk objects.

    Lines that are blank or whitespace-only are skipped entirely.
    """
    lines = [l.strip() for l in raw_text.splitlines() if l.strip()]

    chunks: list[Chunk] = []
    current = Chunk(topic="History")

    for line in lines:
        if _is_header(line):
            # Flush the current chunk (even if empty) and start a new one
            if current.lines:
                chunks.append(current)
            current = Chunk(topic=_detect_topic(line), lines=[line])
        else:
            current.lines.append(line)

    if current.lines:
        chunks.append(current)

    return chunks


def extract_facts(chunk: Chunk) -> list[Fact]:
    """
    Extract individual facts from a chunk.

    Filters out:
    - Lines shorter than 10 characters (likely stray symbols / headers).
    - Lines that triggered the header detector (they were already used for
      topic detection, not content).
    """
    facts: list[Fact] = []

    for line in chunk.lines:
        if len(line) < 10:
            continue
        if _is_header(line):
            continue  # skip the header line itself

        facts.append(
            Fact(
                topic=chunk.topic,
                front=line[:200],
                back=line,
                is_numerical=bool(_NUMBER_RE.search(line)),
            )
        )

    return facts
