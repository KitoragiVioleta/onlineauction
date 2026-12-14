from decimal import Decimal
from datetime import datetime, timedelta

import pytest

from onlineauction.acquiring_service import AcquiringService
from onlineauction.auction import Auction
from onlineauction.auction_status import AuctionStatus
from onlineauction.bid import Bid
from onlineauction.bid_operation_result import BidOperationResult, Failure
from onlineauction.bid_record import BidRecord
from onlineauction.bidder import Bidder
from onlineauction.lot import Lot
from onlineauction.moderator import Moderator
from onlineauction.seller import Seller


def make_lot(persistence):
    return Lot("lot-1", "Вінтажний годинник", Decimal("100"), persistence)


@pytest.mark.parametrize("participant_id,display_name", [
    ("", "Олена"),
    ("bidder-1", ""),
])
def test_participant_validation(participant_id, display_name):
    with pytest.raises(ValueError):
        Bidder(participant_id, display_name)


def test_acquiring_service_merchant_id_validation():
    with pytest.raises(ValueError):
        AcquiringService("")


@pytest.mark.parametrize("lot_id,description,starting_price", [
    ("", "Годинник", Decimal("100")),
    ("lot-1", "", Decimal("100")),
    ("lot-1", "Годинник", None),
    ("lot-1", "Годинник", Decimal("-1")),
])
def test_lot_constructor_validation(persistence, lot_id, description, starting_price):
    with pytest.raises(ValueError):
        Lot(lot_id, description, starting_price, persistence)


def test_lot_requires_persistence():
    with pytest.raises(ValueError):
        Lot("lot-1", "Годинник", Decimal("100"), None)


def make_auction(persistence):
    start = datetime(2026, 12, 14, 10)
    lot = make_lot(persistence)
    auction = Auction(
        "auction-1", lot, start, start + timedelta(hours=1),
        Decimal("5"), AcquiringService(),
    )
    auction.status = AuctionStatus.ACTIVE
    return auction, lot, start


def test_auction_constructor_validation(persistence):
    start = datetime(2026, 12, 14, 10)
    lot = make_lot(persistence)
    with pytest.raises(ValueError):
        Auction("", lot, start, start + timedelta(hours=1), Decimal("5"), AcquiringService())
    with pytest.raises(ValueError):
        Auction("a", None, start, start + timedelta(hours=1), Decimal("5"), AcquiringService())
    with pytest.raises(ValueError):
        Auction("a", lot, None, start + timedelta(hours=1), Decimal("5"), AcquiringService())
    with pytest.raises(ValueError):
        Auction("a", lot, start, None, Decimal("5"), AcquiringService())
    with pytest.raises(ValueError):
        Auction("a", lot, start, start, Decimal("5"), AcquiringService())
    with pytest.raises(ValueError):
        Auction("a", lot, start, start + timedelta(hours=1), Decimal("-1"), AcquiringService())
    with pytest.raises(ValueError):
        Auction("a", lot, start, start + timedelta(hours=1), Decimal("5"), None)


@pytest.mark.parametrize("bid_id,amount,submitted_at,bidder", [
    ("", Decimal("100"), datetime.now(), Bidder("b", "Олена")),
    ("b", None, datetime.now(), Bidder("b", "Олена")),
    ("b", Decimal("-1"), datetime.now(), Bidder("b", "Олена")),
    ("b", Decimal("100"), None, Bidder("b", "Олена")),
    ("b", Decimal("100"), datetime.now(), None),
])
def test_bid_constructor_validation(bid_id, amount, submitted_at, bidder):
    with pytest.raises(ValueError):
        Bid(bid_id, amount, submitted_at, bidder)


@pytest.mark.parametrize("kwargs", [
    {"bid_id": "", "lot_id": "lot", "amount": Decimal("100"), "submitted_at": datetime.now(), "bidder_id": "b", "bidder_name": "Олена"},
    {"bid_id": "b", "lot_id": None, "amount": Decimal("100"), "submitted_at": datetime.now(), "bidder_id": "b", "bidder_name": "Олена"},
    {"bid_id": "b", "lot_id": "lot", "amount": None, "submitted_at": datetime.now(), "bidder_id": "b", "bidder_name": "Олена"},
    {"bid_id": "b", "lot_id": "lot", "amount": Decimal("100"), "submitted_at": None, "bidder_id": "b", "bidder_name": "Олена"},
    {"bid_id": "b", "lot_id": "lot", "amount": Decimal("100"), "submitted_at": datetime.now(), "bidder_id": None, "bidder_name": "Олена"},
    {"bid_id": "b", "lot_id": "lot", "amount": Decimal("100"), "submitted_at": datetime.now(), "bidder_id": "b", "bidder_name": None},
])
def test_bid_record_validation(kwargs):
    with pytest.raises(ValueError):
        BidRecord(**kwargs)


def test_bid_operation_result_validation():
    with pytest.raises(ValueError):
        BidOperationResult(True, Failure.INVALID_DATA, "Неправильний успіх")
    with pytest.raises(ValueError):
        BidOperationResult(False, Failure.NONE, "Неправильна відмова")
    with pytest.raises(ValueError):
        BidOperationResult(False, Failure.INVALID_DATA, None)


def test_seller_owned_lot_validation(persistence):
    seller = Seller("s", "Продавець", lambda i, d, p: Lot(i, d, p, persistence))
    owned = seller.create_lot("lot-1", "Годинник", Decimal("100"))
    other = Lot("lot-2", "Інший", Decimal("100"), persistence)
    with pytest.raises(ValueError):
        seller.create_auction(
            "a", other, datetime.now(), datetime.now() + timedelta(hours=1),
            Decimal("5"), AcquiringService(),
        )
    assert seller.can_perform(owned)
    assert not seller.can_perform(other)


def test_bidder_and_auction_participant_validation(persistence):
    bidder = Bidder("b", "Олена")
    with pytest.raises(ValueError):
        bidder.place_bid(None, Decimal("100"), datetime.now())
    auction, lot, start = make_auction(persistence)
    before = tuple(lot.bids)
    assert not auction.place_bid(None, Decimal("100"), start + timedelta(minutes=10))
    assert tuple(lot.bids) == before


def test_auction_active_time_and_increment_validation(persistence):
    auction, lot, start = make_auction(persistence)
    bidder = Bidder("b", "Олена")
    auction.status = AuctionStatus.DRAFT
    before = tuple(lot.bids)
    assert not auction.place_bid(bidder, Decimal("100"), start + timedelta(minutes=10))
    assert tuple(lot.bids) == before

    auction.status = AuctionStatus.ACTIVE
    assert not auction.place_bid(bidder, Decimal("100"), start - timedelta(seconds=1))
    assert not auction.place_bid(bidder, Decimal("99"), start + timedelta(minutes=10))
    assert auction.place_bid(bidder, Decimal("100"), start + timedelta(minutes=10))
    before = tuple(lot.bids)
    assert not auction.place_bid(Bidder("b2", "Іван"), Decimal("104"), start + timedelta(minutes=20))
    assert tuple(lot.bids) == before


def test_moderator_missing_lot_and_empty_reason(persistence):
    moderator = Moderator("m", "Модератор")
    with pytest.raises(ValueError):
        moderator.approve(None)
    lot = make_lot(persistence)
    start = datetime(2026, 12, 14, 10)
    auction = Auction("a", lot, start, start + timedelta(hours=1), Decimal("5"), AcquiringService())
    auction.status = AuctionStatus.ON_MODERATION
    with pytest.raises(ValueError):
        moderator.reject(auction, "")
    assert auction in moderator.reviewed_auctions


@pytest.mark.parametrize("candidate", [None])
def test_lot_candidate_validation(persistence, candidate):
    lot = make_lot(persistence)
    before_bids = tuple(lot.bids)
    before_records = tuple(persistence.find_all_bids())
    assert lot.add_bid(candidate).failure == Failure.INVALID_DATA
    assert lot.update_bid("missing", candidate).failure == Failure.INVALID_DATA
    assert tuple(lot.bids) == before_bids
    assert tuple(persistence.find_all_bids()) == before_records
