from dataclasses import dataclass
from decimal import Decimal
from datetime import datetime


@dataclass(frozen=True)
class BidRecord:
    bid_id: str
    lot_id: str
    amount: Decimal
    submitted_at: datetime
    bidder_id: str
    bidder_name: str

    def __post_init__(self):
        if self.bid_id is None or not self.bid_id.strip():
            raise ValueError("Ідентифікатор ставки не може бути порожнім")
        if self.lot_id is None:
            raise ValueError("Ідентифікатор лоту не може бути null")
        if self.amount is None:
            raise ValueError("Сума ставки не може бути null")
        if self.submitted_at is None:
            raise ValueError("Час подання не може бути null")
        if self.bidder_id is None:
            raise ValueError("Ідентифікатор учасника не може бути null")
        if self.bidder_name is None:
            raise ValueError("Ім’я учасника не може бути null")

    @staticmethod
    def from_bid(lot_id: str, bid):
        return BidRecord(
            bid.bid_id, lot_id, bid.amount, bid.submitted_at,
            bid.bidder.participant_id, bid.bidder.display_name,
        )
