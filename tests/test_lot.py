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


def test_lot_works_with_fake_persistence_without_sqlite():
    class FakePersistence:
        def __init__(self):
            self.records = []
        def find_all_bids(self):
            return list(self.records)
        def bid_id_exists(self, bid_id):
            return any(record.bid_id == bid_id for record in self.records)
        def save_bid(self, lot_id, bid):
            from onlineauction.bid_record import BidRecord
            self.records.append(BidRecord.from_bid(lot_id, bid))
        def update_bid(self, bid_id, amount, bidder_id, bidder_name):
            return True
        def delete_bid(self, bid_id):
            return True

    fake = FakePersistence()
    lot = Lot("lot-1", "Годинник", Decimal("100"), fake)
    result = lot.add_bid("bid-1", Decimal("125"), "bidder-1", "Олена")
    assert result.successful
    assert len(fake.records) == 1
