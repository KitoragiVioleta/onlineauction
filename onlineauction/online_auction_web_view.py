from dataclasses import dataclass
from .online_auction_web_response import OnlineAuctionWebResponse
from .bid_operation_result import Failure


@dataclass(frozen=True)
class BidView:
    bid_id: str
    amount: object
    submitted_at: str
    bidder_id: str
    bidder_name: str


@dataclass(frozen=True)
class Message:
    message: str


class OnlineAuctionWebView:
    def read(self, result):
        if result is None:
            raise ValueError("Результат читання не може бути null")
        if not result.successful:
            return self.failure_response(result)
        bids = [
            {
                "bidId": bid.bid_id,
                "amount": bid.amount,
                "submittedAt": bid.submitted_at.isoformat(),
                "bidderId": bid.bidder_id,
                "bidderName": bid.bidder_name,
            }
            for bid in result.value
        ]
        return OnlineAuctionWebResponse(200, bids)

    def added(self, result):
        return self.mutation_response(result, 201)

    def updated(self, result):
        return self.mutation_response(result, 200)

    def deleted(self, result):
        return self.mutation_response(result, 200)

    def invalid_request(self):
        return self.message_response(400, "Запит має містити коректні дані у форматі JSON")

    def mutation_response(self, result, success_status):
        if result is None:
            raise ValueError("Результат операції не може бути null")
        if result.successful:
            return self.message_response(success_status, result.message)
        return self.failure_response(result)

    def failure_response(self, result):
        status = {
            Failure.INVALID_DATA: 400,
            Failure.NOT_FOUND: 404,
            Failure.CHANGE_FORBIDDEN: 409,
            Failure.STORAGE_ERROR: 500,
        }.get(result.failure)
        if status is None:
            raise ValueError("Успішний результат не є відмовою")
        return self.message_response(status, result.message)

    def message_response(self, status, message):
        return OnlineAuctionWebResponse(status, {"message": message})
