# BoonScroll — Agent Instructions

> Always read this file before touching any BoonScroll code.

---

## Project Overview

**BoonScroll** is an Indian exam prep app (think TikTok for UPSC facts). Users swipe through
flashcard-style content — Facts, Numbers, Mnemonics, and Random mixes — organized by exam and topic.

- **Android app**: `C:\Code\Android\BoonScroll\` → `in.lehana.boonscroll`
- **Backend API**: `C:\Code\Android\BoonScroll\backend\` → FastAPI + PostgreSQL (Dockerized)
- **Deployment target**: `ssh.aidhunik.com` (see Deployment section)
- **Content source**: Google Doc `1YsIRlyj-qw1DnJWzx_v__TyUx5WnNq_oPXb9Tu7TX8k` (UPSC notes)
- **Play Store**: `in.lehana.boonscroll` under `aidhunik@gmail.com` account (not yet submitted)
- **GitHub**: https://github.com/Akum030/BoonScroll.git

---

## Android App

### Package & Identity
- Package: `in.lehana.boonscroll`
- Keystore: `C:\Code\Android\BoonScroll\boonscroll-release.keystore` / alias: `boonscroll` / pass: `boonscroll123`
- **NEVER commit the keystore. NEVER delete it.**

### Architecture
Single Activity, Navigation Compose, Clean Architecture:
```
in.lehana.boonscroll/
├── di/                    # Hilt modules (DatabaseModule, NetworkModule, RepositoryModule)
├── data/
│   ├── local/             # Room DB, DAOs, CardEntity
│   ├── remote/            # Retrofit (BoonScrollApiService), DTOs
│   └── repository/        # CardRepositoryImpl + CardRemoteMediator (Paging 3)
├── domain/
│   ├── model/             # CardType, Exam, ExamCard, Topic
│   └── repository/        # CardRepository (interface)
└── ui/
    ├── component/         # ExamCardItem (flip card with 3D animation)
    ├── navigation/        # Screen.kt, AppNavHost.kt
    ├── screen/
    │   ├── home/          # HomeScreen + HomeViewModel (exam selector)
    │   ├── topic/         # TopicScreen + TopicViewModel (card type + topics)
    │   └── feed/          # FeedScreen + FeedViewModel (swipe-up infinite feed)
    └── theme/             # Color.kt, Theme.kt, Type.kt
```

### Card Types (domain/model/CardType.kt)
| Type | Display | Emoji | Color |
|------|---------|-------|-------|
| FACT | Facts | 📌 | Dark navy (#0D1B4B) |
| NUMBER | Numbers | 🔢 | Dark green (#0B3D0B) |
| MNEMONIC | Mnemonics | 🧠 | Deep purple (#1A0A3D) |
| RANDOM | Random | 🎲 | Gradient |

### Screen Flow
`HomeScreen` → (tap UPSC) → `TopicScreen` → (tap topic + card type) → `FeedScreen`

### Build
```powershell
# Debug APK
.\gradlew.bat assembleDebug

# Release AAB (for Play Store)
.\gradlew.bat bundleRelease
# Output: app\build\outputs\bundle\release\app-release.aab
```

### Config (local.properties — NOT committed)
```properties
API_BASE_URL=https://api.aidhunik.com
GOOGLE_WEB_CLIENT_ID=<from Firebase Console>
ADMOB_APP_ID=ca-app-pub-3940256099942544~3347511713
```

### Before first build
1. Place `google-services.json` in `app/` (from Firebase Console → add Android app → package: `in.lehana.boonscroll`)
2. Add `API_BASE_URL` to `local.properties` pointing at the backend

---

## Backend (FastAPI + PostgreSQL)

### Location
`C:\Code\Android\BoonScroll\backend\`

### Routes
| Method | Path | Description |
|--------|------|-------------|
| GET | `/health` | Health check → `{"status": "ok"}` |
| GET | `/api/v1/exams` | List all exams (UPSC available, others coming soon) |
| GET | `/api/v1/topics?exam=UPSC` | Topics for an exam with card count |
| GET | `/api/v1/feed?exam=UPSC&topic=History&type=fact&page=0` | Paginated card feed |

### Card type param values: `fact` `number` `mnemonic` `random`

### Local development
```bash
cd backend
cp .env.example .env   # fill in GEMINI_API_KEY
docker compose up
# API: http://localhost:8000
# DB: postgres://boonscroll:boonscroll@localhost:5432/boonscroll
```

### Content ingestion (run once to seed the DB)
```bash
docker compose exec api python -m ingestion.ingest
```
This reads the Google Doc, chunks by topic, stores Fact cards, and uses Gemini to generate
Number + Mnemonic variants.

### Adding new content
1. Update the Google Doc (add sections in the same emoji-marker format)
2. Re-run ingestion: `docker compose exec api python -m ingestion.ingest`
   - Currently appends; duplicates are possible (see Known Issues)

### Database schema
```sql
CREATE TABLE cards (
    id SERIAL PRIMARY KEY,
    exam VARCHAR(50),      -- "UPSC"
    topic VARCHAR(100),    -- "History"
    card_type VARCHAR(20), -- "fact" | "number" | "mnemonic" | "random"
    front TEXT,            -- question / prompt side
    back TEXT,             -- answer / full content side
    difficulty INTEGER,    -- 1-3
    source VARCHAR(50),    -- "google_doc" | "generated"
    created_at TIMESTAMPTZ DEFAULT NOW()
);
```

---

## Deployment to ssh.aidhunik.com

> See the full handoff prompt in `docs/DEPLOY_HANDOFF.md`

### Quick steps (after SSH access):
```bash
# 1. Pull the repo
git clone https://github.com/Akum030/BoonScroll.git /opt/boonscroll
cd /opt/boonscroll/backend

# 2. Create .env (fill in real values)
cp .env.example .env
nano .env

# 3. Start services
docker compose up -d

# 4. Seed content
docker compose exec api python -m ingestion.ingest

# 5. Verify
curl http://localhost:8000/health
```

### Traefik / reverse proxy
The backend should be exposed at `https://api.aidhunik.com` (or a subdomain).
Add Docker labels to `docker-compose.yml` following the Lehana.in Traefik pattern
(see `C:\Users\paras\.github\copilot-instructions.md` → Traefik routing rules).

---

## Known Issues & Deferred Items

| Issue | Status | Notes |
|-------|--------|-------|
| Ingestion is append-only (no upsert) | ⏳ Pending | Re-running creates duplicates. Add unique constraint on `(exam, topic, card_type, front)` |
| No auth on API endpoints | ⏳ Pending | Add `X-API-Key` header before public deployment |
| google-services.json not committed | ⏳ Pending | Get from Firebase Console for `in.lehana.boonscroll` |
| AdMob not wired | ⏳ Deferred | Add after Play Store approval |
| User progress / streak tracking | ⏳ Deferred | Need User + CardProgress Room entities |
| ProfileScreen | ⏳ Deferred | Not built yet |
| SSC, NEET, GATE, CAT content | ⏳ Deferred | Exams shown as "Coming Soon" |
| Duplicate card detection on re-ingest | ⏳ Deferred | See Known Issues |

---

## Required Validation Before Any Release

- [ ] `.\gradlew.bat test` passes
- [ ] App opens to HomeScreen (UPSC gold tile visible)
- [ ] Tapping UPSC → TopicScreen shows 7 topics + 4 card type chips
- [ ] Tapping History + Fact → FeedScreen loads and cards are swipeable
- [ ] Card flip animation works (tap to flip)
- [ ] Backend: `curl https://api.aidhunik.com/health` → `{"status":"ok"}`
- [ ] Backend: `/api/v1/feed?exam=UPSC&topic=History&type=fact` returns ≥1 card

---

## Session Logging

All session prompts go in `docs/prompts.md`. All task tracking in `docs/tasks.md`.
Follow the global prompt-logging protocol in `C:\Users\paras\.github\instructions\v2\prompt-logging-and-summarization.instructions.md`.
