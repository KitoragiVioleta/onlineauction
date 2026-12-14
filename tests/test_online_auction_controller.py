from decimal import Decimal

from onlineauction.lot import Lot
from onlineauction.online_auction_controller import OnlineAuctionController
from onlineauction.online_auction_web_view import OnlineAuctionWebView


def test_controller_adds_bid(persistence):
    lot = Lot("lot-1", "Годинник", Decimal("100"), persistence)
    controller = OnlineAuctionController(lot, OnlineAuctionWebView())
    response = controller.add_bid("bid-1", Decimal("125"), "b", "Олена")
    assert response.status_code == 201
