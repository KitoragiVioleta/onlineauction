from onlineauction.moderator import Moderator


def test_moderator_can_perform_with_lot(persistence):
    from onlineauction.lot import Lot
    from decimal import Decimal
    moderator = Moderator("m", "Модератор")
    lot = Lot("lot-1", "Годинник", Decimal("100"), persistence)
    assert moderator.can_perform(lot)
