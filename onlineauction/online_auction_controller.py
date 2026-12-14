from decimal import Decimal
from .bid import Bid


class OnlineAuctionController:
    def __init__(self, lot, web_view):
        if lot is None:
            raise ValueError("Лот не може бути null")
        if web_view is None:
            raise ValueError("Вигляд не може бути null")
        self.lot = lot
        self.web_view = web_view

    def read_bids(self):
        return self.web_view.read(self.lot.read_bids())

    def add_bid(self, bid_id, amount, bidder_id, bidder_name):
        candidate = Bid.request(bid_id, amount, bidder_id, bidder_name)
        return self.web_view.added(self.lot.add_bid(candidate))

    def update_bid(self, bid_id, amount, bidder_id, bidder_name):
        candidate = Bid.request(bid_id, amount, bidder_id, bidder_name)
        return self.web_view.updated(self.lot.update_bid(bid_id, candidate))

    def delete_bid(self, bid_id):
        return self.web_view.deleted(self.lot.delete_bid(bid_id))

    def invalid_request(self):
        return self.web_view.invalid_request()
