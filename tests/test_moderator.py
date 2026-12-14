import pytest

from onlineauction.moderator import Moderator
from onlineauction.lot import Lot
from onlineauction.auction import Auction
from decimal import Decimal
from datetime import datetime, timedelta
from onlineauction.acquiring_service import AcquiringService


def test_reject_with_empty_reason_changes_history_before_exception(persistence):
    moderator = Moderator("m", "Модератор")
    lot = Lot("lot-1", "Годинник", Decimal("100"), persistence)
    auction = Auction("a", lot, datetime.now(), datetime.now() + timedelta(hours=1), Decimal("1"), AcquiringService())
    auction.status = auction.status.ON_MODERATION
    auction.status = __import__("onlineauction.auction_status", fromlist=["AuctionStatus"]).AuctionStatus.ON_MODERATION
    with pytest.raises(ValueError):
        moderator.reject(auction, "")
    assert auction in moderator.reviewed_auctions
