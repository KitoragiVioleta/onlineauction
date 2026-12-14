from decimal import Decimal
from datetime import datetime
import pytest

from onlineauction.bid import Bid
from onlineauction.bidder import Bidder


def test_bid_requires_bid_id():
    with pytest.raises(ValueError):
        Bid("", Decimal("100"), datetime.now(), Bidder("b", "Олена"))


def test_bid_preserves_values():
    submitted = datetime(2026, 12, 14, 10, 15, 30)
    bid = Bid("bid-1", Decimal("125.00"), submitted, Bidder("b", "Олена"))
    assert bid.amount == Decimal("125.00")
    assert bid.submitted_at == submitted
