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

    def __init__(
        self,
        bid_id=None,
        amount=None,
        submitted_at=None,
        bidder=None,
    ):
        if (
            bidder is None
            and hasattr(submitted_at, "participant_id")
            and amount is not None
        ):
            bidder = submitted_at
            submitted_at = amount
            amount = bid_id
            bid_id = str(uuid4())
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

    @classmethod
    def request(cls, bid_id, amount, bidder_id, bidder_name):
        from .bidder import Bidder
        bidder = Bidder.request(bidder_id, bidder_name)
        return cls(bid_id, amount, datetime.now(), bidder)

