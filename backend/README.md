# BoonScroll Backend

FastAPI + PostgreSQL backend for the BoonScroll UPSC exam prep app.
Serves flashcards (fact / number / mnemonic) to the Android client and
ingests content from a Google Doc via Gemini AI.

---

## Quick Start

```bash
cp .env.example .env
# Edit .env: set GEMINI_API_KEY at minimum

docker compose up -d
# API is now live at http://localhost:8000
# Health check: curl http://localhost:8000/health
```

---

## Content Ingestion

Run once after first boot (and again whenever the Google Doc is updated):

```bash
docker compose exec api python -m ingestion.ingest
```

The script reads the configured Google Doc, chunks it by UPSC topic,
generates AI-enhanced cards via Gemini, and writes everything to PostgreSQL.

---

## Environment Variables

| Variable | Required | Default | Description |
|---|---|---|---|
| `DATABASE_URL` | Yes | — | PostgreSQL connection string (`postgresql://user:pass@db:5432/dbname`) |
| `POSTGRES_DB` | Yes | — | Database name (used by the `db` service) |
| `POSTGRES_USER` | Yes | — | Database user |
| `POSTGRES_PASSWORD` | Yes | — | Database password |
| `GEMINI_API_KEY` | Yes | — | Google Gemini API key for card generation |
| `GOOGLE_DOC_ID` | No | `1YsIRlyj-...` | Google Doc ID to ingest content from |
| `GOOGLE_SERVICE_ACCOUNT_JSON` | No | `""` | Path to service account JSON file, or inline JSON string. If empty, the doc must be publicly shared. |

---

## API Endpoints

| Method | Path | Description |
|---|---|---|
| `GET` | `/health` | Liveness check — returns `{"status": "ok"}` |
| `GET` | `/api/v1/exams` | List all supported exams with availability flags |
| `GET` | `/api/v1/topics?exam=UPSC` | List topics for an exam with per-topic card counts |
| `GET` | `/api/v1/feed?exam=UPSC&topic=History&type=random&page=0` | Paginated flashcard feed |

### Feed query parameters

| Parameter | Default | Values |
|---|---|---|
| `exam` | `UPSC` | `UPSC` (only supported exam currently) |
| `topic` | `History` | `History`, `Polity`, `Geography`, `Economy`, `Art & Culture`, `Environment`, `Science & Tech` |
| `type` | `random` | `fact`, `number`, `mnemonic`, `random` (all types) |
| `page` | `0` | Zero-based page index; 20 cards per page |

### Example response (`/api/v1/feed`)

```json
{
  "cards": [
    {
      "id": 1,
      "exam": "UPSC",
      "topic": "History",
      "card_type": "fact",
      "front": "Mehrgarh is one of the earliest Neolithic settlements in South Asia",
      "back": "Mehrgarh is one of the earliest Neolithic settlements in South Asia, dating to ~7000 BC.",
      "difficulty": 1,
      "source": "google_doc"
    }
  ],
  "total": 142,
  "page": 0,
  "has_more": true
}
```

---

## Database Migrations (Alembic)

```bash
# Generate a migration after changing models.py
docker compose exec api alembic revision --autogenerate -m "describe change"

# Apply pending migrations
docker compose exec api alembic upgrade head

# Roll back one step
docker compose exec api alembic downgrade -1
```

On first startup, `main.py` calls `Base.metadata.create_all()` automatically,
so migrations are optional during early development.

---

## Deployment to Ubuntu server (ssh.aidhunik.com)

```bash
# 1. Copy the backend folder to the server
scp -r backend/ user@ssh.aidhunik.com:/opt/boonscroll/

# 2. SSH in and configure
ssh user@ssh.aidhunik.com
cd /opt/boonscroll
cp .env.example .env
nano .env          # fill in real values

# 3. Start services
docker compose up -d --build

# 4. Run first ingestion
docker compose exec api python -m ingestion.ingest
```

To update after code changes:

```bash
git pull  # or scp updated files
docker compose up -d --build api
```

---

## Project Layout

```
backend/
├── main.py                  # FastAPI app + startup lifecycle
├── config.py                # Pydantic settings (reads .env)
├── database.py              # Async SQLAlchemy engine + session factory
├── models.py                # ORM models (Card, CardTypeEnum)
├── schemas.py               # Pydantic response schemas
├── routes/
│   ├── health.py
│   ├── exams.py
│   ├── topics.py
│   └── feed.py
├── ingestion/
│   ├── google_doc_reader.py # Google Doc export (public URL or service account)
│   ├── chunker.py           # Topic detection + fact extraction
│   ├── card_generator.py    # Gemini mnemonic + number card generation
│   └── ingest.py            # Orchestration script
├── alembic/                 # Migration environment
│   ├── env.py
│   ├── script.py.mako
│   └── versions/
├── alembic.ini
├── requirements.txt
├── Dockerfile
├── docker-compose.yml
└── .env.example
```
