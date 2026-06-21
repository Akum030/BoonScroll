from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from database import engine, Base
from routes import health, exams, topics, feed, auth


@asynccontextmanager
async def lifespan(app: FastAPI):
    # Create all tables on startup (idempotent)
    async with engine.begin() as conn:
        await conn.run_sync(Base.metadata.create_all)
    yield
    # Cleanup: dispose engine on shutdown
    await engine.dispose()


app = FastAPI(
    title="BoonScroll API",
    description="Flashcard backend for BoonScroll exam prep app",
    version="0.1.0",
    lifespan=lifespan,
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(health.router)
app.include_router(exams.router, prefix="/api/v1")
app.include_router(topics.router, prefix="/api/v1")
app.include_router(feed.router, prefix="/api/v1")
app.include_router(auth.router, prefix="/api/v1")
