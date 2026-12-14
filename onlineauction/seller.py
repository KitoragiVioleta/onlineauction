from .auction_participant import AuctionParticipant


class Seller(AuctionParticipant):
    def __init__(self, participant_id: str, display_name: str, lot_creation_callback=None):
        super().__init__(participant_id, display_name)
        self.lots = []
        self._lot_creation_callback = lot_creation_callback

    def get_role(self) -> str:
        return "Продавець"

    def create_lot(self, lot_id: str, description: str, starting_price):
        if self._lot_creation_callback is None:
            raise ValueError("Створювач лоту не налаштований")
        lot = self._lot_creation_callback(lot_id, description, starting_price)
        self.lots.append(lot)
        return lot

