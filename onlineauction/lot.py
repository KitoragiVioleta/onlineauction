from decimal import Decimal
from datetime import datetime
from collections import namedtuple

from .bid import Bid
from .bid_record import BidRecord
from .bid_operation_result import BidOperationResult, Failure
from .bid_persistence_exception import BidPersistenceException
from .bidder import Bidder


class Lot:
    def __init__(self, lot_id: str, description: str, starting_price: Decimal, bid_persistence_service):
        if lot_id is None or not lot_id.strip():
            raise ValueError("Ідентифікатор лоту не може бути порожнім")
        if description is None or not description.strip():
            raise ValueError("Опис лоту не може бути порожнім")
        if starting_price is None:
            raise ValueError("Стартова ціна не може бути null")
        starting_price = starting_price if isinstance(starting_price, Decimal) else Decimal(str(starting_price))
        if starting_price < 0:
            raise ValueError("Стартова ціна не може бути від'ємною")
        if bid_persistence_service is None:
            raise ValueError("Сервіс збереження ставок не може бути null")
        self.lot_id = lot_id
        self.description = description
        self.starting_price = starting_price
        self.bid_persistence_service = bid_persistence_service
        self.bids = []
        self.load_persisted_bids()

    def load_persisted_bids(self):
        for record in self.bid_persistence_service.find_all_bids():
            if record.lot_id == self.lot_id:
                bidder = Bidder(record.bidder_id, record.bidder_name)
                bid = Bid(record.bid_id, record.amount, record.submitted_at, bidder)
                self.bids.append(bid)

    def read_bids(self):
        try:
            persisted = self.bid_persistence_service.find_all_bids()
            persisted = [record for record in persisted if record.lot_id == self.lot_id]
            self.bids.clear()
            for record in persisted:
                bidder = Bidder(record.bidder_id, record.bidder_name)
                self.bids.append(Bid(record.bid_id, record.amount, record.submitted_at, bidder))
            message = "Ставок ще немає" if not persisted else "Список ставок отримано"
            return BidOperationResult.success(message, [BidRecord.from_bid(self.lot_id, bid) for bid in self.bids])
        except BidPersistenceException:
            return BidOperationResult.failure(Failure.STORAGE_ERROR, "Не вдалося прочитати збережені ставки")

    def add_bid(self, *args):
        if len(args) == 1:
            candidate = args[0]
            if candidate is None or candidate.bidder is None:
                return BidOperationResult.failure(Failure.INVALID_DATA, "Дані ставки є обов’язковими")
            return self.add_bid(candidate.bid_id, candidate.amount, candidate.bidder.participant_id, candidate.bidder.display_name)
        if len(args) == 3:
            amount, submitted_at, bidder = args
            bid = Bid(str(__import__("uuid").uuid4()), amount, submitted_at, bidder)
            try:
                self.bid_persistence_service.save_bid(self.lot_id, bid)
                self.bids.append(bid)
                return bid
            except BidPersistenceException:
                raise
        bid_id, amount, bidder_id, bidder_name = args
        validation_message = self.validate_bid_fields(amount, bidder_id, bidder_name)
        if validation_message:
            return BidOperationResult.failure(Failure.INVALID_DATA, validation_message)
        if bid_id is None or not str(bid_id).strip():
            return BidOperationResult.failure(Failure.INVALID_DATA, "Ідентифікатор ставки є обов’язковим")
        try:
            if self.bid_persistence_service.bid_id_exists(bid_id):
                return BidOperationResult.failure(Failure.INVALID_DATA, "Ставка з таким ідентифікатором уже існує")
            bid = Bid(bid_id, amount, datetime.now(), Bidder(bidder_id, bidder_name))
            self.bid_persistence_service.save_bid(self.lot_id, bid)
            self.bids.append(bid)
            return BidOperationResult.success("Ставку успішно додано", BidRecord.from_bid(self.lot_id, bid))
        except BidPersistenceException:
            return BidOperationResult.failure(Failure.STORAGE_ERROR, "Не вдалося зберегти ставку")

    def update_bid(self, bid_id: str, *args):
        if len(args) == 1:
            candidate = args[0]
            if candidate is None or candidate.bidder is None:
                return BidOperationResult.failure(Failure.INVALID_DATA, "Дані ставки є обов’язковими")
            return self.update_bid(bid_id, candidate.amount, candidate.bidder.participant_id, candidate.bidder.display_name)
        amount, bidder_id, bidder_name = args
        index = self.find_bid_index(bid_id)
        if index < 0:
            return BidOperationResult.failure(Failure.NOT_FOUND, "Ставку не знайдено")
        current = self.bids[index]
        if current is self.get_highest_bid():
            return BidOperationResult.failure(Failure.CHANGE_FORBIDDEN, "Найвищу ставку не можна виправити")
        validation_message = self.validate_bid_fields(amount, bidder_id, bidder_name)
        if validation_message:
            return BidOperationResult.failure(Failure.INVALID_DATA, validation_message)
        updated = Bid(current.bid_id, amount, current.submitted_at, Bidder(bidder_id, bidder_name))
        try:
            if not self.bid_persistence_service.update_bid(bid_id, amount, bidder_id, bidder_name):
                return BidOperationResult.failure(Failure.NOT_FOUND, "Ставку не знайдено")
            self.bids[index] = updated
            return BidOperationResult.success("Ставку успішно виправлено", BidRecord.from_bid(self.lot_id, updated))
        except BidPersistenceException:
            return BidOperationResult.failure(Failure.STORAGE_ERROR, "Не вдалося виправити ставку")

    def delete_bid(self, bid_id: str):
        index = self.find_bid_index(bid_id)
        if index < 0:
            return BidOperationResult.failure(Failure.NOT_FOUND, "Ставку не знайдено")
        bid = self.bids[index]
        if bid is self.get_highest_bid():
            return BidOperationResult.failure(Failure.CHANGE_FORBIDDEN, "Найвищу ставку не можна видалити")
        try:
            if not self.bid_persistence_service.delete_bid(bid_id):
                return BidOperationResult.failure(Failure.NOT_FOUND, "Ставку не знайдено")
            self.bids.pop(index)
            return BidOperationResult.success("Ставку успішно видалено", BidRecord.from_bid(self.lot_id, bid))
        except BidPersistenceException:
            return BidOperationResult.failure(Failure.STORAGE_ERROR, "Не вдалося видалити ставку")

    def get_highest_bid(self):
        if not self.bids:
            return None
        return max(self.bids, key=lambda bid: (bid.amount, bid.submitted_at))

    def find_bid_index(self, bid_id):
        for index, bid in enumerate(self.bids):
            if bid.bid_id == bid_id:
                return index
        return -1

    def validate_bid_fields(self, amount, bidder_id, bidder_name):
        if bidder_id is None or not str(bidder_id).strip():
            return "Ідентифікатор учасника є обов’язковим"
        if bidder_name is None or not str(bidder_name).strip():
            return "Ім’я учасника є обов’язковим"
        if amount is None:
            return "Сума ставки має бути додатним числом"
        amount = amount if isinstance(amount, Decimal) else Decimal(str(amount))
        if amount <= 0:
            return "Сума ставки має бути додатним числом"
        if amount < self.starting_price:
            return "Сума ставки не може бути нижчою за стартову ціну лоту"
        return None

    def getLotId(self):
        return self.lot_id

    def getDescription(self):
        return self.description

    def getStartingPrice(self):
        return self.starting_price

    def getBids(self):
        return tuple(self.bids)

    def getHighestBid(self):
        return self.get_highest_bid()

    def readBids(self):
        return self.read_bids()

    def addBid(self, *args):
        return self.add_bid(*args)

    def updateBid(self, *args):
        return self.update_bid(*args)

    def deleteBid(self, bid_id):
        return self.delete_bid(bid_id)
