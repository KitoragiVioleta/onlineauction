from decimal import Decimal
from datetime import datetime

from onlineauction.lot import Lot
from onlineauction.bidder import Bidder
from onlineauction.bid_operation_result import Failure


def test_lot_add_and_read(persistence):
    lot = Lot("lot-1", "Вінтажний годинник", Decimal("100.00"), persistence)
    result = lot.add_bid("bid-1", Decimal("125.00"), "bidder-1", "Олена")
    assert result.successful
    read = lot.read_bids()
    assert len(read.value) == 1
    assert read.value[0].amount == Decimal("125.00")


def test_duplicate_bid_and_state_is_unchanged(persistence):
    lot = Lot("lot-1", "Вінтажний годинник", Decimal("100.00"), persistence)
    lot.add_bid("bid-1", Decimal("125"), "bidder-1", "Олена")
    before = lot.get_bids if hasattr(lot, "get_bids") else lot.bids
    result = lot.add_bid("bid-1", Decimal("130"), "bidder-2", "Іван")
    assert not result.successful
    assert result.message == "Ставка з таким ідентифікатором уже існує"
    assert len(before) == 1


def test_update_and_delete_highest_are_forbidden(persistence):
    lot = Lot("lot-1", "Вінтажний годинник", Decimal("100"), persistence)
    lot.add_bid("bid-1", Decimal("125"), "bidder-1", "Олена")
    updated = lot.update_bid("bid-1", Decimal("130"), "bidder-1", "Олена")
    assert updated.failure == Failure.CHANGE_FORBIDDEN
    deleted = lot.delete_bid("bid-1")
    assert deleted.failure == Failure.CHANGE_FORBIDDEN
