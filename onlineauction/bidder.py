from .auction_participant import AuctionParticipant
from .trading_rules import ITradingRules


class Bidder(AuctionParticipant, ITradingRules):
    def __init__(self, participant_id: str, display_name: str):
        super().__init__(participant_id, display_name)
        self.submitted_bids = []

    @classmethod
    def request(cls, bidder_id: str, bidder_name: str):
        bidder = cls.__new__(cls)
        bidder._participant_id = bidder_id
        bidder._display_name = bidder_name
        bidder.submitted_bids = []
        return bidder

    def get_role(self) -> str:
        return "Учасник торгів"

    def can_perform(self, lot) -> bool:
        return lot is not None

    def place_bid(self, auction, amount, submitted_at):
        if auction is None:
            raise ValueError("Аукціон не може бути null")
        if not self.can_perform(auction.lot):
            return False
        return auction.place_bid(self, amount, submitted_at)

    def record_bid(self, bid):
        self.submitted_bids.append(bid)
