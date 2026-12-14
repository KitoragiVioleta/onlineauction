from decimal import Decimal
from datetime import datetime, timedelta

from onlineauction.auction import Auction
from onlineauction.auction_status import AuctionStatus
from onlineauction.acquiring_service import AcquiringService
from onlineauction.lot import Lot
from onlineauction.bidder import Bidder


def test_auction_accepts_only_active_bid(persistence):
    start = datetime(2026, 12, 14, 10)
    lot = Lot("lot-1", "Вінтажний годинник", Decimal("100"), persistence)
    auction = Auction("auction-1", lot, start, start + timedelta(hours=1), Decimal("5"), AcquiringService())
    bidder = Bidder("b", "Олена")
    assert not auction.place_bid(bidder, Decimal("100"), start + timedelta(minutes=10))
    auction.status = AuctionStatus.ACTIVE
    assert auction.place_bid(bidder, Decimal("100"), start + timedelta(minutes=10))
