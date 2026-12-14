import sqlite3
from datetime import datetime
from decimal import Decimal
from .bid_record import BidRecord
from .bid_persistence_exception import BidPersistenceException


class SqliteBidPersistenceService:
    def __init__(self, connection):
        if connection is None:
            raise ValueError("З’єднання з SQLite не може бути null")
        self.connection = connection
        self.initialize_schema()

    def initialize_schema(self):
        try:
            self.connection.execute(
                """CREATE TABLE IF NOT EXISTS bids (
                    row_id INTEGER PRIMARY KEY AUTOINCREMENT,
                    bid_id TEXT,
                    lot_id TEXT NOT NULL,
                    amount TEXT NOT NULL,
                    submitted_at TEXT NOT NULL,
                    bidder_id TEXT NOT NULL,
                    bidder_name TEXT NOT NULL
                )"""
            )
            columns = self.connection.execute("PRAGMA table_info(bids)").fetchall()
            if not any(row[1].lower() == "bid_id" for row in columns):
                self.connection.execute("ALTER TABLE bids ADD COLUMN bid_id TEXT")
            self.connection.execute("DELETE FROM bids WHERE bid_id IS NULL OR TRIM(bid_id) = ''")
            self.connection.execute("CREATE UNIQUE INDEX IF NOT EXISTS idx_bids_bid_id ON bids(bid_id)")
            self.connection.commit()
        except sqlite3.Error as exc:
            self.connection.rollback()
            raise BidPersistenceException("Не вдалося підготувати таблицю ставок SQLite", exc)

    def clear_bids(self):
        try:
            self.connection.execute("DELETE FROM bids")
            self.connection.commit()
        except sqlite3.Error as exc:
            raise BidPersistenceException("Не вдалося очистити попередні ставки", exc)

    def save_bid(self, lot_id: str, bid):
        record = BidRecord.from_bid(lot_id, bid)
        try:
            self.connection.execute(
                """INSERT INTO bids (bid_id, lot_id, amount, submitted_at, bidder_id, bidder_name)
                   VALUES (?, ?, ?, ?, ?, ?)""",
                (record.bid_id, record.lot_id, str(record.amount), record.submitted_at.isoformat(),
                 record.bidder_id, record.bidder_name),
            )
            self.connection.commit()
        except sqlite3.Error as exc:
            self.connection.rollback()
            raise BidPersistenceException("Не вдалося зберегти прийняту ставку", exc)

    def find_all_bids(self):
        try:
            rows = self.connection.execute(
                """SELECT bid_id, lot_id, amount, submitted_at, bidder_id, bidder_name
                   FROM bids ORDER BY row_id"""
            ).fetchall()
            records = []
            for row in rows:
                try:
                    records.append(BidRecord(
                        row[0], row[1], Decimal(row[2]), datetime.fromisoformat(row[3]),
                        row[4], row[5],
                    ))
                except (ValueError, ArithmeticError) as exc:
                    raise BidPersistenceException("Збережений запис ставки має некоректний формат", exc)
            return records
        except sqlite3.Error as exc:
            raise BidPersistenceException("Не вдалося прочитати збережені ставки", exc)

    def bid_id_exists(self, bid_id: str):
        try:
            return self.connection.execute("SELECT 1 FROM bids WHERE bid_id = ?", (bid_id,)).fetchone() is not None
        except sqlite3.Error as exc:
            raise BidPersistenceException("Не вдалося перевірити ідентифікатор ставки", exc)

    def update_bid(self, bid_id: str, amount, bidder_id: str, bidder_name: str):
        try:
            amount = amount if isinstance(amount, Decimal) else Decimal(str(amount))
            cursor = self.connection.execute(
                "UPDATE bids SET amount = ?, bidder_id = ?, bidder_name = ? WHERE bid_id = ?",
                (str(amount), bidder_id, bidder_name, bid_id),
            )
            self.connection.commit()
            return cursor.rowcount == 1
        except sqlite3.Error as exc:
            self.connection.rollback()
            raise BidPersistenceException("Не вдалося виправити ставку", exc)

    def delete_bid(self, bid_id: str):
        try:
            cursor = self.connection.execute("DELETE FROM bids WHERE bid_id = ?", (bid_id,))
            self.connection.commit()
            return cursor.rowcount == 1
        except sqlite3.Error as exc:
            self.connection.rollback()
            raise BidPersistenceException("Не вдалося видалити ставку", exc)

    def clearBids(self):
        return self.clear_bids()

    def saveBid(self, lot_id, bid):
        return self.save_bid(lot_id, bid)

    def findAllBids(self):
        return self.find_all_bids()

    def bidIdExists(self, bid_id):
        return self.bid_id_exists(bid_id)

    def updateBid(self, bid_id, amount, bidder_id, bidder_name):
        return self.update_bid(bid_id, amount, bidder_id, bidder_name)

    def deleteBid(self, bid_id):
        return self.delete_bid(bid_id)
