# Task Log — BoonScroll

> **Purpose**: Structured task tracker for every session.
> **Last updated**: 2026-06-20

---

## Session: 2026-06-19 — Initial full scaffold (Android + Backend)

| # | Task | Status | Notes |
|---|------|--------|-------|
| 1 | Domain models (CardType, Exam, ExamCard, Topic, CardRepository) | ✅ Done | @Stable, companion lists |
| 2 | Data layer remote (CardDto, BoonScrollApiService) | ✅ Done | Moshi + Retrofit |
| 3 | Data layer local (CardEntity, CardDao, BoonScrollDatabase) | ✅ Done | Room, Flow, PagingSource |
| 4 | CardRepositoryImpl + CardRemoteMediator | ✅ Done | Pager + RemoteMediator |
| 5 | DI modules (Database, Network, Repository) | ✅ Done | Hilt SingletonComponent |
| 6 | Home screen + ViewModel | ✅ Done | Grid, gold UPSC, Soon overlays |
| 7 | Topic screen + ViewModel | ✅ Done | CardType chips, topic list |
| 8 | Feed screen + ViewModel | ✅ Done | PagingData, LoadState, swipe hint |
| 9 | ExamCardItem component | ✅ Done | 3D flip, per-type colors, difficulty dots |
| 10 | Navigation (Screen, AppNavHost) | ✅ Done | Sealed routes, navArguments |
| 11 | Theme (Color, Theme, Type) | ✅ Done | Dark Material3, gold/navy |
| 12 | BoonScrollApp + MainActivity | ✅ Done | HiltAndroidApp, enableEdgeToEdge |
| 13 | AndroidManifest + XML resources | ✅ Done | 7 files |
| 14 | gradle.properties | ✅ Done | 4 required + perf flags |
| 15 | Build files (build.gradle.kts, libs.versions.toml, settings.gradle.kts) | ✅ Done | KSP, in.lehana.boonscroll, AGP 8.5.2 |
| 16 | FastAPI backend (main.py, models, routes, ingestion) | ✅ Done | 25 Python files + Docker |
| 17 | AGENTS.md + .gitignore + docs/DEPLOY_HANDOFF.md | ✅ Done | Full architecture + deployment prompt |

**Log**:
- 18:49 — Created directory structure
- 18:50-18:58 — Wrote all 36 files in parallel batches

---

## Agent Deferred

| # | Item | Deferred On | Reason | Status |
|---|------|-------------|--------|--------|
| 1 | ProfileScreen | 2026-06-19 | Not in file list | Pending |
| 2 | app/build.gradle.kts | 2026-06-19 | Not in file list | Pending |
| 3 | AdMob integration | 2026-06-19 | After Play Store approval | Pending |
| 4 | Authentication | 2026-06-19 | Future CredentialManager | ✅ Done (2026-06-20) |
| 5 | Ingest dedup (upsert) | 2026-06-19 | Appends on each run; need unique constraint | Pending |
| 6 | API key protection on endpoints | 2026-06-19 | Pre-public launch task | Pending |
| 7 | google-services.json | 2026-06-19 | Get from Firebase Console for in.lehana.boonscroll | Pending |
| 8 | Traefik routing on ssh.aidhunik.com | 2026-06-19 | Configure when server provisioned | ✅ Done (2026-06-20) |
| 9 | Fill GEMINI_API_KEY + FIREBASE_SERVICE_ACCOUNT_JSON on server | 2026-06-20 | Secrets — user must do manually | ⏳ Pending |
| 10 | `docker compose -f docker-compose.server.yml up -d --build` on server | 2026-06-20 | After secrets filled | ⏳ Pending |
| 11 | Run `python -m ingestion.ingest` inside container to seed cards | 2026-06-20 | After containers healthy | ⏳ Pending |
| 12 | Add google-services.json for BoonScroll Firebase project | 2026-06-20 | From playstore@aidhunik.com Firebase Console | ⏳ Pending |
| 13 | Enable Phone Auth in Firebase Console for BoonScroll | 2026-06-20 | Authentication → Sign-in method → Phone | ⏳ Pending |
| 14 | Add SHA-1 to Firebase for BoonScroll (from Play Console app signing cert) | 2026-06-20 | Required for Google Sign-In to work | ⏳ Pending |

## Agent Suggestions

| # | Suggestion | Raised On | Priority | Status |
|---|-----------|-----------|----------|--------|
| 1 | Write build.gradle.kts next with all deps | 2026-06-19 | High | Open |
| 2 | Define BuildConfig.API_BASE_URL in buildConfigField | 2026-06-19 | High | Open |
| 3 | Add Room schema export KSP arg + commit schemas | 2026-06-19 | Med | Open |
| 4 | Add Retry button in FeedScreen LoadState.Error | 2026-06-19 | Med | Open |
| 5 | Instrument card visibility for seen-tracking (ProfileScreen) | 2026-06-19 | Low | Open |
| 6 | Add upsert to ingestion (unique constraint on exam+topic+type+front) | 2026-06-19 | High | Open |
| 7 | Add Admin ingest endpoint (POST /api/v1/admin/ingest) to trigger remotely | 2026-06-19 | Med | Open |
| 8 | Structure Google Doc with explicit ## headers per topic for better chunking | 2026-06-19 | Med | Open |

---

## Session: 2026-06-20 — Play Store launch + privacy policy pages

| # | Task | Status | Notes |
|---|------|--------|-------|
| 1 | Create boonscroll.lehana.in and baddy.lehana.in DNS records | ✅ Done | Via Cloudflare script on server; 4 records created |
| 2 | Create privacy policy page boonscroll.lehana.in/privacy | ✅ Done | FastAPI container with BoonScroll-specific HTML |
| 3 | Create privacy policy page baddy.lehana.in/privacy | ✅ Done | FastAPI container with Baddy Buddy-specific HTML |
| 4 | Update Baddy Buddy privacy URL in Play Console | ✅ Done | app-content → edit declaration → https://baddy.lehana.in/privacy |
| 5 | Set BoonScroll privacy URL in Play Console | ✅ Done | app-content → start declaration → https://boonscroll.lehana.in/privacy |
| 6 | BoonScroll visible on Play Store | ⚠️ Partial | Internal testing active (opt-in link works); store listing incomplete for production |
| 7 | Fix all Play Console errors | ⚠️ Partial | Privacy URLs fixed; Baddy Buddy violation will clear in 24-48h; BoonScroll has 9 more declarations |

**Log**:
- Ran Cloudflare DNS script on server: boonscroll + baddy for both lehana.in and aidhunik.com
- Created /root/code/frontend/boonscroll-lehana-in/ and /root/code/frontend/baddy-lehana-in/ directories
- Added services to docker-compose.yml; both containers built and started successfully
- Used Playwright automation to navigate Play Console app-content and update privacy URLs
- Confirmed both URLs return HTTP 200 and contain app-specific content
- Key learnings: Play Console deep-link navigation requires clicking through the SPA; `locator('button').filter({ hasText })` is the reliable selector pattern


---

## Session: 2026-06-20 — Swipe gate, login flow, backend deployment

| # | Task | Status | Notes |
|---|------|--------|-------|
| 1 | FeedViewModel: inject SessionManager, expose showLoginGate, add onCardVisible() | ✅ Done | maxSeenIndex tracker avoids double-counting |
| 2 | FeedScreen: LazyListState scroll tracking, LoginGateSheet integration | ✅ Done | snapshotFlow on firstVisibleIndex |
| 3 | Firebase Auth + Credential Manager deps in build.gradle.kts | ✅ Done | BOM 33.7.0, credentials 1.3.0, googleid 1.1.1 |
| 4 | SessionManager.kt — DataStore daily swipe counter (10/day) | ✅ Done | Resets on date change; showLoginGate flow |
| 5 | AuthModule.kt — Hilt provides FirebaseAuth | ✅ Done | SingletonComponent |
| 6 | LoginViewModel.kt — Phone OTP + Google Credential Manager sign-in | ✅ Done | Saves user to DataStore on success |
| 7 | LoginScreen.kt — LoginGateSheet bottom sheet | ✅ Done | Dark #1A1D2E, phone + OTP + Google |
| 8 | Backend: auth route (POST /api/v1/auth/verify via firebase-admin) | ✅ Done | routes/auth.py; firebase-admin added to requirements |
| 9 | Backend: docker-compose.server.yml with Traefik labels | ✅ Done | api.boonscroll.lehana.in + root_default network |
| 10 | DNS record api.boonscroll.lehana.in | ✅ Done | 82.112.235.26, Cloudflare DNS-only |
| 11 | Rsync backend to /root/code/boonscroll-backend/ | ✅ Done | tar-over-SSH; .env template on server |
| 12 | Server continuation prompt | ✅ Done | Stored in scratchpad; see below |

**Log**:
- FeedViewModel rewritten: SessionManager injected, showLoginGate and isLoggedIn flows exposed, onCardVisible(index) increments daily count on new max index only
- FeedScreen updated: LazyListState + snapshotFlow → onCardVisible; showLoginGate triggers LoginGateSheet; sheet blocks dismiss until user logs in
- LoginGateSheet: ModalBottomSheet with confirmValueChange preventing swipe-dismiss when limit is hit
- firebase-admin==6.5.0 added to requirements.txt; FIREBASE_SERVICE_ACCOUNT_JSON added to config.py and .env.example
- routes/auth.py: POST /api/v1/auth/verify — initializes Firebase Admin once, verifies ID token, returns uid/phone/name/email
- docker-compose.server.yml created with Traefik-aware config (two networks: boonscroll_internal + root_default external)
- DNS api.boonscroll.lehana.in → 82.112.235.26 created via /root/certbot-cloudflare/add_dns_record.sh
- tar | ssh transfer successful; all routes including auth.py confirmed on server

---

## 🕐 Agent Deferred (updated 2026-06-20)

| # | Item | Deferred On | Reason | Status |
|---|------|-------------|--------|--------|
| 1 | BoonScroll store listing (screenshots, feature graphic) | 2026-06-20 | Requires screenshots from running app/emulator | ⏳ Pending |
| 2 | BoonScroll 9 remaining app content declarations | 2026-06-20 | Ads, Sign-in details, Data safety, Target audience etc. | ⏳ Pending |
| 3 | BoonScroll closed testing track | 2026-06-20 | Requires complete store listing | ⏳ Pending |
| 4 | Baddy Buddy policy violation clearance | 2026-06-20 | Auto-clears when Google re-evaluates new URL | ⏳ Pending (24-48h) |
| 5 | Add Retry button in FeedScreen LoadState.Error | 2026-06-19 | Code task | ⏳ Pending |
| 6 | Instrument card visibility for seen-tracking | 2026-06-19 | ProfileScreen feature | ⏳ Pending |
| 7 | Add upsert to ingestion (unique constraint) | 2026-06-19 | Backend | ⏳ Pending |
| 8 | Add Admin ingest endpoint (POST /api/v1/admin/ingest) | 2026-06-19 | Backend | ⏳ Pending |

---

## 💡 Agent Suggestions (updated 2026-06-20)

| # | Suggestion | Raised On | Priority | Status |
|---|-----------|-----------|----------|--------|
| 1 | Complete BoonScroll app content declarations quickly (most are radio buttons) | 2026-06-20 | High | ⏳ Open |
| 2 | Capture BoonScroll screenshots on emulator and automate upload | 2026-06-20 | High | ⏳ Open |
| 3 | Use generated banner image as BoonScroll feature graphic | 2026-06-20 | Med | ⏳ Open |
| 4 | After store listing done, submit for closed testing (same pipeline as other apps) | 2026-06-20 | High | ⏳ Open |
| 5 | Add MAPS_API_KEY to Baddy Buddy local.properties before production | 2026-06-19 | High | ⏳ Open |
