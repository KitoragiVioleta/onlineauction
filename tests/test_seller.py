from decimal import Decimal

from onlineauction.seller import Seller


def test_seller_creates_lot_with_callback(persistence):
    from onlineauction.lot import Lot
    seller = Seller("s", "Продавець", lambda i, d, p: Lot(i, d, p, persistence))
    lot = seller.create_lot("lot-1", "Годинник", Decimal("100"))
    assert lot.lot_id == "lot-1"
