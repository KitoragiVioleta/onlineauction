from decimal import Decimal
from datetime import datetime
import pytest

from onlineauction.bid_record import BidRecord


def test_bid_record_requires_fields():
    with pytest.raises(ValueError):
        BidRecord("", "lot-1", Decimal("100"), datetime.now(), "b", "Олена")


def test_bid_record_preserves_decimal_and_iso_time():
    time = datetime(2026, 12, 14, 10, 15, 30)
    record = BidRecord("bid-1", "lot-1", Decimal("125.00"), time, "b", "Олена")
    assert record.amount == Decimal("125.00")
    assert record.submitted_at.isoformat() == "2026-12-14T10:15:30"
