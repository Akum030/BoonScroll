# BoonScroll — Backend Deployment Handoff

> This document is your complete guide for deploying and continuing development of
> the BoonScroll backend on `ssh.aidhunik.com`.

---

## 📍 Where things are

| Item | Location |
|------|----------|
| Android app | `C:\Code\Android\BoonScroll\` (Windows dev machine) |
| Backend source | `C:\Code\Android\BoonScroll\backend\` |
| GitHub repo | https://github.com/Akum030/BoonScroll.git |
| Server | `ssh.aidhunik.com` (user: root or ec2-user) |
| Deploy folder on server | `/opt/boonscroll/` |
| API URL (once deployed) | `https://api.aidhunik.com` (or subdomain you choose) |
| Google Doc (UPSC notes) | `1YsIRlyj-qw1DnJWzx_v__TyUx5WnNq_oPXb9Tu7TX8k` |
| Gemini API key | Get from https://aistudio.google.com/app/apikey |

---

## 🚀 Step 1: First-time deployment on ssh.aidhunik.com

SSH into the server, then run:

```bash
# 1. Install Docker (if not already installed)
curl -fsSL https://get.docker.com | sh
systemctl enable docker && systemctl start docker

# 2. Clone the repo
git clone https://github.com/Akum030/BoonScroll.git /opt/boonscroll
cd /opt/boonscroll/backend

# 3. Create and fill the .env file
cp .env.example .env
nano .env
```

Fill `.env` with:
```env
DATABASE_URL=postgresql://boonscroll:boonscroll@db:5432/boonscroll
POSTGRES_DB=boonscroll
POSTGRES_USER=boonscroll
POSTGRES_PASSWORD=boonscroll        # Change this in production!
GEMINI_API_KEY=your_gemini_key_here
GOOGLE_DOC_ID=1YsIRlyj-qw1DnJWzx_v__TyUx5WnNq_oPXb9Tu7TX8k
```

```bash
# 4. Start services (API + PostgreSQL)
docker compose up -d

# 5. Check they're running
docker compose ps
docker compose logs api --tail=20

# 6. Test health
curl http://localhost:8000/health
# Expected: {"status":"ok","service":"boonscroll-api","version":"0.1.0"}

# 7. Seed the database from the Google Doc
docker compose exec api python -m ingestion.ingest
# This takes 2-5 minutes (Gemini API calls for mnemonic generation)
# Expected: "✅ Ingestion complete. N cards added/updated."

# 8. Verify content was added
curl "http://localhost:8000/api/v1/topics?exam=UPSC"
curl "http://localhost:8000/api/v1/feed?exam=UPSC&topic=History&type=fact&page=0"
```

---

## 🌐 Step 2: Expose the API publicly via Nginx (no Traefik)

If the server uses Nginx directly (not Traefik):

```bash
apt install nginx -y

cat > /etc/nginx/sites-available/boonscroll <<'EOF'
server {
    listen 80;
    server_name api.aidhunik.com;

    location / {
        proxy_pass http://127.0.0.1:8000;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    }
}
EOF

ln -s /etc/nginx/sites-available/boonscroll /etc/nginx/sites-enabled/
nginx -t && systemctl reload nginx

# SSL via certbot
apt install certbot python3-certbot-nginx -y
certbot --nginx -d api.aidhunik.com
```

If the server already uses Traefik (like the Lehana.in architecture), add Docker labels
to `docker-compose.yml` `api` service following the pattern in
`C:\Users\paras\.github\copilot-instructions.md`.

---

## 🔄 Step 3: Updating the app (after code changes on Windows)

```bash
cd /opt/boonscroll
git pull origin main
cd backend
docker compose up -d --build api
docker compose logs api --tail=20
```

---

## 📅 Step 4: Daily content ingestion (cron)

To automatically ingest new Google Doc content every night:

```bash
crontab -e
# Add this line (runs at 2 AM daily):
0 2 * * * cd /opt/boonscroll/backend && docker compose exec -T api python -m ingestion.ingest >> /var/log/boonscroll-ingest.log 2>&1
```

---

## 🏗️ Current state of the project

### What's built:
- ✅ FastAPI backend with `/health`, `/exams`, `/topics`, `/feed` routes
- ✅ PostgreSQL with async SQLAlchemy + Alembic migrations
- ✅ Google Doc reader (exports the doc as plain text via HTTP)
- ✅ Topic chunker (splits doc content by UPSC topic using keyword heuristics)
- ✅ Gemini-powered card generator (creates Mnemonics + Number cards from raw facts)
- ✅ Docker Compose setup (API + DB, with healthcheck)
- ✅ Android app (29 Kotlin files): HomeScreen → TopicScreen → FeedScreen

### What's NOT done yet (next sessions):
1. **Dedup on re-ingestion** — currently appends; running ingest twice creates duplicate cards.
   Fix: add `UNIQUE (exam, topic, card_type, front)` constraint + `ON CONFLICT DO NOTHING`.

2. **API authentication** — all endpoints are open. Add `X-API-Key` header before public launch.

3. **google-services.json** — needed for the Android app's Firebase integration.
   Get from Firebase Console: add Android app with package `in.lehana.boonscroll`.

4. **ProfileScreen** — not built. Needs streak tracking + cards-seen count (Room).

5. **User progress tracking** — no User model or CardProgress table yet.

6. **AdMob** — not wired (will do after Play Store approval).

---

## 🤖 Prompt to continue development in a new Claude session

Copy-paste this into Claude Code once you have SSH access to `ssh.aidhunik.com`:

---

```
I need to continue work on BoonScroll — an Android exam prep app (UPSC flashcards, swipe-up feed).

Project context:
- Android app: in.lehana.boonscroll — at C:\Code\Android\BoonScroll\ (already built, 29 Kotlin files, all screens scaffolded)
- Backend: FastAPI + PostgreSQL at C:\Code\Android\BoonScroll\backend\ (fully Dockerized)
- GitHub: https://github.com/Akum030/BoonScroll.git
- AGENTS.md at repo root has full architecture details

The backend is deployed at ssh.aidhunik.com under /opt/boonscroll/backend.
Docker compose is running (API + PostgreSQL). The Google Doc has been ingested.

I need you to:
1. Read AGENTS.md first (it has the full architecture)
2. [DESCRIBE YOUR NEXT TASK HERE — e.g., "Fix duplicate cards on re-ingestion", "Add user progress tracking", "Build ProfileScreen"]

Key files to know:
- Backend: /opt/boonscroll/backend/ (main.py, models.py, routes/, ingestion/)
- Android: All screens at app/src/main/java/in/lehana/boonscroll/
- DB schema: cards table (id, exam, topic, card_type, front, back, difficulty, source, created_at)
- API: GET /api/v1/feed?exam=UPSC&topic=History&type=fact&page=0

Card types: fact, number, mnemonic, random
UPSC topics: History, Polity, Geography, Economy, Art & Culture, Environment, Science & Tech
```

---

## 🛑 Security checklist before public launch

- [ ] Change default PostgreSQL password in `.env`
- [ ] Add `X-API-Key` middleware to the FastAPI app
- [ ] Rate-limit the `/feed` endpoint (use `slowapi`)
- [ ] Set `DEBUG=false` in config (currently uvicorn default)
- [ ] Don't expose port 5432 (PostgreSQL) publicly — it's internal to Docker network only

---

## 📞 Support

Android build issues: See `C:\Users\paras\.github\instructions\android.instructions.md`
Lehana.in server architecture: See `C:\Users\paras\.github\copilot-instructions.md`
Play Store publishing: See `C:\Code\Android\ReturnRemind\scripts\` for reference scripts
