from dataclasses import dataclass
from decimal import Decimal
from datetime import datetime
from uuid import uuid4


@dataclass(frozen=True)
class Bid:
    bid_id: str
    amount: Decimal
    submitted_at: datetime
    bidder: object
    validate: bool = True

    def __init__(self, *args, bid_id=None, amount=None, submitted_at=None, bidder=None, validate=True):
        if len(args) == 3:
            amount, submitted_at, bidder = args
            bid_id = str(uuid4())
        elif len(args) == 4:
            bid_id, amount, submitted_at, bidder = args
        elif len(args) == 5:
            bid_id, amount, submitted_at, bidder, validate = args
        if bid_id is None:
            bid_id = str(uuid4())
        if validate:
            if not isinstance(bid_id, str) or not bid_id.strip():
                raise ValueError("Ідентифікатор ставки не може бути порожнім")
            if amount is None:
                raise ValueError("Сума ставки не може бути null")
            amount = amount if isinstance(amount, Decimal) else Decimal(str(amount))
            if amount < 0:
                raise ValueError("Сума ставки не може бути від'ємною")
            if submitted_at is None:
                raise ValueError("Час ставки не може бути null")
            if bidder is None:
                raise ValueError("Учасник ставки не може бути null")
        object.__setattr__(self, "bid_id", bid_id)
        object.__setattr__(self, "amount", amount)
        object.__setattr__(self, "submitted_at", submitted_at)
        object.__setattr__(self, "bidder", bidder)
        object.__setattr__(self, "validate", validate)

    @classmethod
    def request(cls, bid_id, amount, bidder_id, bidder_name):
        from .bidder import Bidder
        bidder = Bidder.request(bidder_id, bidder_name)
        return cls(bid_id, amount, None, bidder, False)

    def get_bid_id(self):
        return self.bid_id

    def get_amount(self):
        return self.amount

    def get_submitted_at(self):
        return self.submitted_at

    def get_bidder(self):
        return self.bidder

