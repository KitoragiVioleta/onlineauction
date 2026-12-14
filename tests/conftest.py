import pytest
import sqlite3
from pathlib import Path

from onlineauction.sqlite_bid_persistence_service import SqliteBidPersistenceService


@pytest.fixture
def sqlite_connection():
    connection = sqlite3.connect(":memory:")
    yield connection
    connection.close()


@pytest.fixture
def persistence(sqlite_connection):
    return SqliteBidPersistenceService(sqlite_connection)


@pytest.fixture(scope="session", autouse=True)
def application_database_is_unchanged():
    app_db = Path(__file__).resolve().parent.parent / "data" / "onlineauction.db"
    before = (
        app_db.exists(),
        app_db.stat().st_mtime_ns if app_db.exists() else None,
        app_db.stat().st_size if app_db.exists() else None,
    )
    yield
    after = (
        app_db.exists(),
        app_db.stat().st_mtime_ns if app_db.exists() else None,
        app_db.stat().st_size if app_db.exists() else None,
    )
    assert after == before
