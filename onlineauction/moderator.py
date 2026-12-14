from .auction_participant import AuctionParticipant
from .trading_rules import ITradingRules


class Moderator(AuctionParticipant, ITradingRules):
    def __init__(self, participant_id: str, display_name: str):
        super().__init__(participant_id, display_name)
        self.reviewed_auctions = []

    def get_role(self) -> str:
        return "Модератор"

    def can_perform(self, lot) -> bool:
        return lot is not None

    def approve(self, auction):
        self.require_reviewable_auction(auction)
        self.reviewed_auctions.append(auction)
        auction.approve()

    def reject(self, auction, reason=None):
        self.require_reviewable_auction(auction)
        self.reviewed_auctions.append(auction)
        auction.reject("лот не відповідає вимогам модерації" if reason is None else reason)

    def require_reviewable_auction(self, auction):
        if auction is None or not self.can_perform(auction.lot):
            raise ValueError("Модератор не може перевірити відсутній лот")
