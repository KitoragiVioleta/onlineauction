import json
from decimal import Decimal
from pathlib import Path

from flask import Flask, request, jsonify, send_from_directory, Response
from werkzeug.serving import make_server

from .web_server_startup_exception import WebServerStartupException


class AddBidRequest:
    def __init__(self, bid_id=None, amount=None, bidder_id=None, bidder_name=None):
        self.bid_id = bid_id
        self.amount = amount
        self.bidder_id = bidder_id
        self.bidder_name = bidder_name


class UpdateBidRequest:
    def __init__(self, amount=None, bidder_id=None, bidder_name=None):
        self.amount = amount
        self.bidder_id = bidder_id
        self.bidder_name = bidder_name


class FlaskWebServer:
    def __init__(self):
        static_folder = Path(__file__).resolve().parent / "static"
        self.app = Flask(__name__, static_folder=str(static_folder), static_url_path="")
        self.controller = None
        self.server = None

    def start(self, controller, port: int):
        if controller is None:
            raise ValueError("Контролер не може бути null")
        self.register_routes(controller)
        try:
            self.server = make_server("localhost", port, self.app)
        except OSError as exc:
            raise WebServerStartupException("Не вдалося прив’язати вебсервер до порту", exc)
        print("Вебсервер запущено: http://localhost:8080/")
        self.server.serve_forever()

    def bind(self, controller, port: int):
        if controller is None:
            raise ValueError("Контролер не може бути null")
        self.register_routes(controller)
        try:
            self.server = make_server("localhost", port, self.app)
        except OSError as exc:
            raise WebServerStartupException("Не вдалося прив’язати вебсервер до порту", exc)
        return self.server

    def serve(self):
        if self.server is None:
            raise WebServerStartupException("Вебсервер не прив’язано")
        self.server.serve_forever()

    def register_routes(self, controller):
        self.controller = controller

        @self.app.route("/", methods=["GET"])
        def index():
            return send_from_directory(str(Path(__file__).resolve().parent / "static"), "index.html")

        @self.app.route("/api/onlineauction", methods=["GET"])
        def read_bids():
            return self._write_response(self.controller.read_bids())

        @self.app.route("/api/onlineauction", methods=["POST"])
        def add_bid():
            payload = self._read_request(
                ("bidId", "amount", "bidderId", "bidderName"),
            )
            if payload is None:
                return self._write_response(self.controller.invalid_request())
            return self._write_response(self.controller.add_bid(
                payload.get("bidId"), payload.get("amount"),
                payload.get("bidderId"), payload.get("bidderName"),
            ))

        @self.app.route("/api/onlineauction/<bid_id>", methods=["PUT"])
        def update_bid(bid_id):
            payload = self._read_request(("amount", "bidderId", "bidderName"))
            if payload is None:
                return self._write_response(self.controller.invalid_request())
            return self._write_response(self.controller.update_bid(
                bid_id, payload.get("amount"), payload.get("bidderId"), payload.get("bidderName"),
            ))

        @self.app.route("/api/onlineauction/<bid_id>", methods=["DELETE"])
        def delete_bid(bid_id):
            return self._write_response(self.controller.delete_bid(bid_id))

    def _read_request(self, allowed_fields):
        try:
            payload = json.loads(request.get_data(as_text=True), parse_float=Decimal)
            if not isinstance(payload, dict):
                return None
            if set(payload) - set(allowed_fields):
                return None
            if "bidderId" in payload and not isinstance(payload["bidderId"], str):
                return None
            if "bidderName" in payload and not isinstance(payload["bidderName"], str):
                return None
            if "bidId" in payload and not isinstance(payload["bidId"], str):
                return None
            if "amount" in payload and not isinstance(payload["amount"], (Decimal, int)):
                return None
            return payload
        except (json.JSONDecodeError, UnicodeDecodeError):
            return None

    def _write_response(self, response):
        body = response.body
        if isinstance(body, (list, dict)):
            text = self._encode_json(body)
            return Response(text, status=response.status_code, mimetype="application/json")
        return jsonify(body), response.status_code

    def _encode_json(self, value):
        if isinstance(value, Decimal):
            return format(value, "f")
        if value is None:
            return "null"
        if value is True:
            return "true"
        if value is False:
            return "false"
        if isinstance(value, (int, float)):
            return str(value)
        if isinstance(value, str):
            return json.dumps(value, ensure_ascii=False)
        if isinstance(value, list):
            return "[" + ",".join(self._encode_json(item) for item in value) + "]"
        if isinstance(value, dict):
            return "{" + ",".join(
                json.dumps(str(key), ensure_ascii=False) + ":" + self._encode_json(item)
                for key, item in value.items()
            ) + "}"
        return json.dumps(str(value), ensure_ascii=False)

    def stop(self):
        pass
