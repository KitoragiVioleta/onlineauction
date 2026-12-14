from decimal import Decimal

from onlineauction.flask_web_server import FlaskWebServer
from onlineauction.lot import Lot
from onlineauction.online_auction_controller import OnlineAuctionController
from onlineauction.online_auction_web_view import OnlineAuctionWebView


def test_get_empty_and_post(persistence):
    lot = Lot("lot-1", "Годинник", Decimal("100"), persistence)
    server = FlaskWebServer()
    server.controller = OnlineAuctionController(lot, OnlineAuctionWebView())
    server._register_routes()
    client = server.app.test_client()
    assert client.get("/api/onlineauction").status_code == 200
    assert client.get("/api/onlineauction").get_json() == []
    response = client.post("/api/onlineauction", json={
        "bidId": "bid-1", "amount": 125.00, "bidderId": "b", "bidderName": "Олена",
    })
    assert response.status_code == 201


def test_get_read_failure_message(persistence):
    class BrokenPersistence:
        def __init__(self):
            self.calls = 0
        def find_all_bids(self):
            self.calls += 1
            if self.calls == 1:
                return []
            from onlineauction.bid_persistence_exception import BidPersistenceException
            raise BidPersistenceException("Не вдалося прочитати збережені ставки")

    lot = Lot("lot-1", "Годинник", Decimal("100"), BrokenPersistence())
    server = FlaskWebServer()
    server.controller = OnlineAuctionController(lot, OnlineAuctionWebView())
    server._register_routes()
    response = server.app.test_client().get("/api/onlineauction")
    assert response.status_code == 500
    assert response.get_json()["message"] == "Не вдалося прочитати збережені ставки"
