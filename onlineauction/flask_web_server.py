import json
from decimal import Decimal
from pathlib import Path

from flask import Flask, request, jsonify, send_from_directory, Response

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

    def start(self, controller, port: int):
        if controller is None:
            raise ValueError("Контролер не може бути null")
        self.controller = controller
        self._register_routes()
        try:
            self.app.run(host="localhost", port=port, debug=False, use_reloader=False)
        except Exception as exc:
            raise WebServerStartupException("Не вдалося прив’язати вебсервер до порту", exc)

    def _register_routes(self):
        if getattr(self.app, "_onlineauction_routes_registered", False):
            return
        self.app._onlineauction_routes_registered = True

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
        if isinstance(body, list):
            encoded_items = []
            for item in body:
                amount = item["amount"]
                amount_marker = f"__decimal__:{format(amount, 'f')}" if isinstance(amount, Decimal) else amount
                encoded_items.append({
                    "bidId": item["bidId"],
                    "amount": amount_marker,
                    "submittedAt": item["submittedAt"],
                    "bidderId": item["bidderId"],
                    "bidderName": item["bidderName"],
                })
            text = json.dumps(encoded_items, ensure_ascii=False)
            text = text.replace(
                '"__decimal__:', '',
            ).replace(
                '"}', '"}',
            )
            # Number markers are represented as "__decimal__:125.00"; remove quotes around them.
            import re
            text = re.sub(r'"__decimal__:([^"]*)"', r'\1', text)
            return Response(text, status=response.status_code, mimetype="application/json")
        return jsonify(body), response.status_code

    def stop(self):
        pass
