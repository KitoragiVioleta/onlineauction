import pytest
import sqlite3

from onlineauction.sqlite_bid_persistence_service import SqliteBidPersistenceService


@pytest.fixture
def sqlite_connection():
    connection = sqlite3.connect(":memory:")
    yield connection
    connection.close()


@pytest.fixture
def persistence(sqlite_connection):
    return SqliteBidPersistenceService(sqlite_connection)
