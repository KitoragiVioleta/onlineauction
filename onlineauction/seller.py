from .auction_participant import AuctionParticipant
from .trading_rules import ITradingRules
from .auction import Auction


class Seller(AuctionParticipant, ITradingRules):
    def __init__(self, participant_id: str, display_name: str, lot_creation_callback=None):
        super().__init__(participant_id, display_name)
        self.lots = []
        self._lot_creation_callback = lot_creation_callback

    def get_role(self) -> str:
        return "Продавець"

    def can_perform(self, lot) -> bool:
        return lot is not None and lot in self.lots

    def create_lot(self, lot_id: str, description: str, starting_price):
        if self._lot_creation_callback is None:
            raise ValueError("Створювач лоту не налаштований")
        lot = self._lot_creation_callback(lot_id, description, starting_price)
        self.lots.append(lot)
        print(
            f"Створення лоту: {lot.lot_id} ({lot.description}), "
            f"стартова ціна {lot.starting_price}"
        )
        return lot

    def create_auction(
        self,
        auction_id: str,
        lot,
        start_time,
        end_time,
        minimum_increment,
        acquiring_service,
    ):
        if not self.can_perform(lot):
            raise ValueError("Продавець не може створити аукціон без лоту")
        return Auction(
            auction_id,
            lot,
            start_time,
            end_time,
            minimum_increment,
            acquiring_service,
        )

    def submit_for_moderation(self, auction):
        self.require_owned_auction(auction)
        auction.submit_for_moderation()

    def withdraw(self, auction):
        self.require_owned_auction(auction)
        auction.withdraw()

    def get_lots(self):
        return tuple(self.lots)

    def require_owned_auction(self, auction):
        if auction is None or not self.can_perform(auction.lot):
            raise ValueError(
                "Продавець не може виконати операцію для чужого або відсутнього лоту"
            )

