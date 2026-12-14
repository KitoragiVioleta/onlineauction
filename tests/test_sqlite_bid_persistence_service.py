from decimal import Decimal
from datetime import datetime

from onlineauction.bid import Bid
from onlineauction.bidder import Bidder


def test_save_and_find_preserves_plain_decimal_and_iso_time(persistence):
    bid = Bid("bid-1", Decimal("125.00"), datetime(2026, 12, 14, 10, 15, 30), Bidder("b", "Олена"))
    persistence.save_bid("lot-1", bid)
    records = persistence.find_all_bids()
    assert records[0].amount == Decimal("125.00")
    assert records[0].submitted_at.isoformat() == "2026-12-14T10:15:30"
    assert persistence.bid_id_exists("bid-1")
