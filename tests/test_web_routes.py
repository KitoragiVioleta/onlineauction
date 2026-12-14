from decimal import Decimal
import json

from onlineauction.bid_persistence_exception import BidPersistenceException
from onlineauction.flask_web_server import FlaskWebServer
from onlineauction.lot import Lot
from onlineauction.online_auction_controller import OnlineAuctionController
from onlineauction.online_auction_web_view import OnlineAuctionWebView


def make_server(persistence):
    lot = Lot("lot-1", "Годинник", Decimal("100"), persistence)
    server = FlaskWebServer()
    server.register_routes(OnlineAuctionController(lot, OnlineAuctionWebView()))
    return server, lot


class MemoryPersistence:
    def __init__(self):
        self.records = []
        self.fail_read = False
        self.fail_save = False
        self.fail_update = False
        self.fail_delete = False

    def clear_bids(self):
        self.records.clear()

    def find_all_bids(self):
        if self.fail_read:
            raise BidPersistenceException("Не вдалося прочитати збережені ставки")
        return list(self.records)

    def save_bid(self, lot_id, bid):
        if self.fail_save:
            raise BidPersistenceException("Не вдалося зберегти ставку")
        from onlineauction.bid_record import BidRecord
        self.records.append(BidRecord.from_bid(lot_id, bid))

    def bid_id_exists(self, bid_id):
        return any(record.bid_id == bid_id for record in self.records)

    def update_bid(self, bid_id, amount, bidder_id, bidder_name):
        if self.fail_update:
            raise BidPersistenceException("Не вдалося виправити ставку")
        for index, record in enumerate(self.records):
            if record.bid_id == bid_id:
                from onlineauction.bid_record import BidRecord
                self.records[index] = BidRecord(
                    bid_id, record.lot_id, amount, record.submitted_at,
                    bidder_id, bidder_name,
                )
                return True
        return False

    def delete_bid(self, bid_id):
        if self.fail_delete:
            raise BidPersistenceException("Не вдалося видалити ставку")
        for index, record in enumerate(self.records):
            if record.bid_id == bid_id:
                self.records.pop(index)
                return True
        return False


def test_get_empty_success_and_decimal_as_json_number(persistence):
    server, lot = make_server(persistence)
    client = server.app.test_client()
    assert client.get("/api/onlineauction").get_json() == []

    lot.add_bid("bid-1", Decimal("125.00"), "bidder-1", "Олена")
    response = client.get("/api/onlineauction")
    assert response.status_code == 200
    assert response.get_json()[0]["amount"] == 125.0
    raw = response.get_data(as_text=True)
    assert '"amount":125.00' in raw or '"amount":125.0' in raw


def test_get_500_exact_message(persistence):
    storage = MemoryPersistence()
    server, _ = make_server(storage)
    storage.fail_read = True
    response = server.app.test_client().get("/api/onlineauction")
    assert response.status_code == 500
    assert response.get_json() == {"message": "Не вдалося прочитати збережені ставки"}


def test_post_success(persistence):
    server, _ = make_server(persistence)
    response = server.app.test_client().post(
        "/api/onlineauction",
        data=json.dumps({
            "bidId": "bid-1", "amount": 125.00,
            "bidderId": "bidder-1", "bidderName": "Олена",
        }),
        content_type="application/json",
    )
    assert response.status_code == 201
    assert response.get_json() == {"message": "Ставку успішно додано"}


def test_post_400_exact_messages(persistence):
    server, _ = make_server(persistence)
    client = server.app.test_client()
    invalid = [
        ({"bidId": "b", "amount": 125, "bidderId": 12, "bidderName": "Олена"}, "Запит має містити коректні дані у форматі JSON"),
        ({"bidId": "", "amount": 125, "bidderId": "b", "bidderName": "Олена"}, "Ідентифікатор ставки є обов’язковим"),
        ({"bidId": "b", "amount": 125, "bidderId": "", "bidderName": "Олена"}, "Ідентифікатор учасника є обов’язковим"),
        ({"bidId": "b", "amount": 125, "bidderId": "b", "bidderName": ""}, "Ім’я учасника є обов’язковим"),
        ({"bidId": "b", "amount": 0, "bidderId": "b", "bidderName": "Олена"}, "Сума ставки має бути додатним числом"),
        ({"bidId": "b", "amount": 99, "bidderId": "b", "bidderName": "Олена"}, "Сума ставки не може бути нижчою за стартову ціну лоту"),
    ]
    for body, message in invalid:
        response = client.post("/api/onlineauction", json=body)
        assert response.status_code == 400
        assert response.get_json() == {"message": message}

    duplicate = client.post(
        "/api/onlineauction",
        json={"bidId": "b", "amount": 125, "bidderId": "b", "bidderName": "Олена"},
    )
    assert duplicate.status_code == 201
    duplicate = client.post(
        "/api/onlineauction",
        json={"bidId": "b", "amount": 130, "bidderId": "b", "bidderName": "Олена"},
    )
    assert duplicate.status_code == 400
    assert duplicate.get_json() == {"message": "Ставка з таким ідентифікатором уже існує"}


def test_post_invalid_json_and_500(persistence):
    server, _ = make_server(persistence)
    client = server.app.test_client()
    invalid = client.post(
        "/api/onlineauction",
        data="{",
        content_type="application/json",
    )
    assert invalid.status_code == 400
    assert invalid.get_json() == {"message": "Запит має містити коректні дані у форматі JSON"}

    storage = MemoryPersistence()
    storage.fail_save = True
    server, _ = make_server(storage)
    response = server.app.test_client().post(
        "/api/onlineauction",
        json={"bidId": "b", "amount": 125, "bidderId": "b", "bidderName": "Олена"},
    )
    assert response.status_code == 500
    assert response.get_json() == {"message": "Не вдалося зберегти ставку"}


def test_post_boolean_amount_is_invalid_json_type(persistence):
    server, lot = make_server(persistence)
    client = server.app.test_client()
    message = {"message": "Запит має містити коректні дані у форматі JSON"}

    for amount in (True, False):
        response = client.post(
            "/api/onlineauction",
            json={"bidId": "b", "amount": amount, "bidderId": "u", "bidderName": "Олена"},
        )
        assert response.status_code == 400
        assert response.get_json() == message
        assert lot.bids == []
        assert persistence.find_all_bids() == []


def test_put_success(persistence):
    server, lot = make_server(persistence)
    lot.add_bid("low", Decimal("125"), "bidder-1", "Олена")
    lot.add_bid("high", Decimal("130"), "bidder-2", "Іван")
    response = server.app.test_client().put(
        "/api/onlineauction/low",
        json={"amount": 130, "bidderId": "bidder-1", "bidderName": "Олена"},
    )
    assert response.status_code == 200
    assert response.get_json() == {"message": "Ставку успішно виправлено"}


def test_put_400_404_409_500(persistence):
    server, lot = make_server(persistence)
    client = server.app.test_client()
    invalid = client.put("/api/onlineauction/b", data="{", content_type="application/json")
    assert invalid.status_code == 400
    assert invalid.get_json() == {"message": "Запит має містити коректні дані у форматі JSON"}

    not_found = client.put(
        "/api/onlineauction/missing",
        json={"amount": 130, "bidderId": "b", "bidderName": "Олена"},
    )
    assert not_found.status_code == 404
    assert not_found.get_json() == {"message": "Ставку не знайдено"}

    lot.add_bid("high", Decimal("125"), "b", "Олена")
    forbidden = client.put(
        "/api/onlineauction/high",
        json={"amount": 130, "bidderId": "b", "bidderName": "Олена"},
    )
    assert forbidden.status_code == 409
    assert forbidden.get_json() == {"message": "Найвищу ставку не можна виправити"}

    storage = MemoryPersistence()
    storage.fail_update = True
    server, lot = make_server(storage)
    lot.add_bid("low", Decimal("125"), "b", "Олена")
    lot.add_bid("high", Decimal("130"), "b", "Олена")
    response = server.app.test_client().put(
        "/api/onlineauction/low",
        json={"amount": 130, "bidderId": "b", "bidderName": "Олена"},
    )
    assert response.status_code == 500
    assert response.get_json() == {"message": "Не вдалося виправити ставку"}


def test_put_boolean_amount_is_invalid_json_type(persistence):
    server, lot = make_server(persistence)
    lot.add_bid("low", Decimal("125"), "bidder-1", "Олена")
    lot.add_bid("high", Decimal("130"), "bidder-2", "Іван")
    client = server.app.test_client()
    message = {"message": "Запит має містити коректні дані у форматі JSON"}
    bids_before = tuple(lot.bids)
    records_before = tuple(persistence.find_all_bids())

    for amount in (True, False):
        response = client.put(
            "/api/onlineauction/low",
            json={"amount": amount, "bidderId": "bidder-1", "bidderName": "Олена"},
        )
        assert response.status_code == 400
        assert response.get_json() == message
        assert tuple(lot.bids) == bids_before
        assert tuple(persistence.find_all_bids()) == records_before


def test_delete_success(persistence):
    server, lot = make_server(persistence)
    lot.add_bid("low", Decimal("125"), "b", "Олена")
    lot.add_bid("high", Decimal("130"), "b", "Олена")
    response = server.app.test_client().delete("/api/onlineauction/low")
    assert response.status_code == 200
    assert response.get_json() == {"message": "Ставку успішно видалено"}


def test_delete_404_409_500(persistence):
    server, lot = make_server(persistence)
    client = server.app.test_client()
    not_found = client.delete("/api/onlineauction/missing")
    assert not_found.status_code == 404
    assert not_found.get_json() == {"message": "Ставку не знайдено"}

    lot.add_bid("high", Decimal("125"), "b", "Олена")
    forbidden = client.delete("/api/onlineauction/high")
    assert forbidden.status_code == 409
    assert forbidden.get_json() == {"message": "Найвищу ставку не можна видалити"}

    storage = MemoryPersistence()
    storage.fail_delete = True
    server, lot = make_server(storage)
    lot.add_bid("low", Decimal("125"), "b", "Олена")
    lot.add_bid("high", Decimal("130"), "b", "Олена")
    response = server.app.test_client().delete("/api/onlineauction/low")
    assert response.status_code == 500
    assert response.get_json() == {"message": "Не вдалося видалити ставку"}
