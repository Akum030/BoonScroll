"""
Alembic environment configuration for BoonScroll.

Key points:
- DATABASE_URL is read from the environment (via config.py / pydantic-settings).
- The async engine is unwrapped to a sync URL for Alembic's standard (synchronous)
  migration runner using run_sync() over the async engine.
- models.py is imported so that autogenerate (`alembic revision --autogenerate`)
  can detect schema changes automatically.
"""

import os
import sys
from logging.config import fileConfig

from alembic import context
from sqlalchemy import engine_from_config, pool

# ── Path fix: make sure the backend package root is importable ─────────────
# This file lives at backend/alembic/env.py; add backend/ to sys.path.
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))

# ── Import app config and models ───────────────────────────────────────────
from config import settings          # noqa: E402 — must be after sys.path fix
import models  # noqa: F401, E402   — registers all ORM models with Base.metadata
from database import Base            # noqa: E402

# ── Alembic Config object ──────────────────────────────────────────────────
config = context.config

# Interpret the config file's logging section
if config.config_file_name is not None:
    fileConfig(config.config_file_name)

# Override the placeholder URL with the real one from the environment.
# Alembic's synchronous runner needs a plain psycopg2 URL (not asyncpg).
_db_url = settings.DATABASE_URL
if "+asyncpg" in _db_url:
    _db_url = _db_url.replace("+asyncpg", "")

config.set_main_option("sqlalchemy.url", _db_url)

# The MetaData object that autogenerate will compare against the live DB
target_metadata = Base.metadata


# ── Migration helpers ──────────────────────────────────────────────────────

def run_migrations_offline() -> None:
    """
    Run migrations in 'offline' mode.

    Generates SQL scripts without connecting to the database.
    Useful for reviewing migrations before applying them.
    """
    url = config.get_main_option("sqlalchemy.url")
    context.configure(
        url=url,
        target_metadata=target_metadata,
        literal_binds=True,
        dialect_opts={"paramstyle": "named"},
    )

    with context.begin_transaction():
        context.run_migrations()


def run_migrations_online() -> None:
    """
    Run migrations in 'online' mode.

    Connects to the database and applies migrations directly.
    """
    connectable = engine_from_config(
        config.get_section(config.config_ini_section, {}),
        prefix="sqlalchemy.",
        poolclass=pool.NullPool,
    )

    with connectable.connect() as connection:
        context.configure(
            connection=connection,
            target_metadata=target_metadata,
            compare_type=True,       # detect column type changes
            compare_server_default=True,  # detect server-default changes
        )

        with context.begin_transaction():
            context.run_migrations()


if context.is_offline_mode():
    run_migrations_offline()
else:
    run_migrations_online()
