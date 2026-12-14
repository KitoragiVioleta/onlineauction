from datetime import datetime
from decimal import Decimal
from .auction_status import AuctionStatus


class Auction:
    def __init__(self, auction_id: str, lot, start_time, end_time, minimum_increment: Decimal, acquiring_service):
        if auction_id is None or not auction_id.strip():
            raise ValueError("Ідентифікатор аукціону не може бути порожнім")
        if lot is None:
            raise ValueError("Лот не може бути null")
        if start_time is None:
            raise ValueError("Час початку не може бути null")
        if end_time is None:
            raise ValueError("Час завершення не може бути null")
        if start_time >= end_time:
            raise ValueError("Час початку має бути раніше часу завершення")
        if minimum_increment is None:
            raise ValueError("Мінімальний крок не може бути від'ємним")
        minimum_increment = minimum_increment if isinstance(minimum_increment, Decimal) else Decimal(str(minimum_increment))
        if minimum_increment < 0:
            raise ValueError("Мінімальний крок не може бути від'ємним")
        if acquiring_service is None:
            raise ValueError("Сервіс еквайрингу не може бути null")
        self.auction_id = auction_id
        self.lot = lot
        self.start_time = start_time
        self.end_time = end_time
        self.minimum_increment = minimum_increment
        self.acquiring_service = acquiring_service
        self.status = AuctionStatus.DRAFT
        self.final_price = None
        self.winner = None
        self.rejection_reason = None

    def submit_for_moderation(self):
        if self.status not in (AuctionStatus.DRAFT, AuctionStatus.REJECTED):
            self.reject_operation("Подання на модерацію", "поточний стан не дозволяє подання")
            return
        previous = self.status
        self.status = AuctionStatus.ON_MODERATION
        print(f"Подання на модерацію: {previous.get_label()} -> {self.status.get_label()}")

    def approve(self):
        if self.status != AuctionStatus.ON_MODERATION:
            self.reject_operation("Схвалення", "поточний стан не На модерації")
            return
        self.status = AuctionStatus.ACTIVE
        print(f"Схвалення: На модерації -> {self.status.get_label()}")

    def reject(self, reason: str):
        if self.status != AuctionStatus.ON_MODERATION:
            self.reject_operation("Відхилення", "поточний стан не На модерації")
            return
        if reason is None or not reason.strip():
            raise ValueError("Причина відхилення не може бути порожньою")
        self.rejection_reason = reason
        self.status = AuctionStatus.REJECTED
        print(f"Відхилення: На модерації -> {self.status.get_label()}; причина: {reason}")

    def withdraw(self):
        if self.status not in (AuctionStatus.DRAFT, AuctionStatus.ON_MODERATION, AuctionStatus.REJECTED):
            self.reject_operation("Зняття", "поточний стан не дозволяє зняття")
            return
        previous = self.status
        self.status = AuctionStatus.WITHDRAWN
        print(f"Зняття: {previous.get_label()} -> {self.status.get_label()}")

    def place_bid(self, bidder, amount, submitted_at=None):
        if bidder is None:
            self.reject_operation("Подання ставки", "учасник ставки не визначений")
            return False
        if self.status != AuctionStatus.ACTIVE:
            self.reject_operation("Подання ставки", "аукціон неактивний")
            return False
        submitted_at = submitted_at or datetime.now()
        if submitted_at is None or submitted_at < self.start_time or submitted_at > self.end_time:
            self.reject_operation("Подання ставки", "ставка поза часовими межами")
            return False
        minimum_amount = self.lot.starting_price
        highest = self.lot.get_highest_bid()
        if highest is not None:
            minimum_amount = highest.amount + self.minimum_increment
        amount = amount if isinstance(amount, Decimal) else Decimal(str(amount)) if amount is not None else None
        if amount is None or amount < minimum_amount:
            self.reject_operation("Подання ставки", "сума нижча за мінімально допустиму")
            return False
        accepted = self.lot.add_bid(amount, submitted_at, bidder)
        bidder.record_bid(accepted)
        print(f"Ставка прийнята: {bidder.display_name}, сума {amount}, прийнятих ставок {len(self.lot.bids)}")
        return True

    def close(self):
        if self.status != AuctionStatus.ACTIVE:
            self.reject_operation("Завершення", "поточний стан не Активні торги")
            return
        highest = self.lot.get_highest_bid()
        if highest is None:
            self.status = AuctionStatus.FINISHED_WITHOUT_WINNER
            print(f"Завершення без переможця: статус {self.status.get_label()}")
            return
        self.winner = highest.bidder
        self.final_price = highest.amount
        self.status = AuctionStatus.FINISHED_WITH_WINNER
        print(f"Завершення з переможцем: {self.winner.display_name}, підсумкова ціна {self.final_price}, статус {self.status.get_label()}")
        print(f"Повідомлення продавцю: аукціон {self.auction_id} завершено; переможець {self.winner.display_name}; підсумкова ціна {self.final_price}")
        print(f"Повідомлення переможцю: {self.winner.display_name}, ви перемогли; підсумкова ціна {self.final_price}")
        self.acquiring_service.charge(self.winner, self.final_price)

    def determine_winner(self):
        highest = self.lot.get_highest_bid()
        return highest.bidder if highest is not None else None

    def reject_operation(self, operation: str, reason: str):
        suffix = f"; прийнятих ставок не змінилося: {len(self.lot.bids)}" if operation == "Подання ставки" else ""
        print(f"Операцію відхилено: {operation}; стан: {self.status.get_label()}; причина: {reason}{suffix}")

    def getAuctionId(self):
        return self.auction_id

    def getLot(self):
        return self.lot

    def getStatus(self):
        return self.status

    def getFinalPrice(self):
        return self.final_price

    def getWinner(self):
        return self.winner

    def getRejectionReason(self):
        return self.rejection_reason

    def submitForModeration(self):
        return self.submit_for_moderation()

    def placeBid(self, bidder, amount, submitted_at=None):
        return self.place_bid(bidder, amount, submitted_at)

    def determineWinner(self):
        return self.determine_winner()
