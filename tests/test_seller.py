from decimal import Decimal

from onlineauction.seller import Seller


def test_seller_creates_lot_with_callback(persistence):
    from onlineauction.lot import Lot
    seller = Seller("s", "Продавець", lambda i, d, p: Lot(i, d, p, persistence))
    lot = seller.create_lot("lot-1", "Годинник", Decimal("100"))
    assert lot.lot_id == "lot-1"


def test_seller_can_perform_only_for_owned_lot(persistence):
    from onlineauction.lot import Lot
    seller = Seller("s", "Продавець", lambda i, d, p: Lot(i, d, p, persistence))
    owned = seller.create_lot("lot-1", "Годинник", Decimal("100"))
    other = Lot("lot-2", "Інший лот", Decimal("100"), persistence)
    assert seller.can_perform(owned)
    assert not seller.can_perform(other)
