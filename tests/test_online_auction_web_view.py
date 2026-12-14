from onlineauction.bid_operation_result import BidOperationResult, Failure
from onlineauction.online_auction_web_view import OnlineAuctionWebView


def test_view_maps_failure_codes_and_messages():
    view = OnlineAuctionWebView()
    assert view.read(BidOperationResult.failure(Failure.STORAGE_ERROR, "Не вдалося прочитати збережені ставки")).status_code == 500
    assert view.added(BidOperationResult.failure(Failure.INVALID_DATA, "Невалідно")).status_code == 400
    assert view.updated(BidOperationResult.failure(Failure.NOT_FOUND, "Ставку не знайдено")).status_code == 404
    assert view.deleted(BidOperationResult.failure(Failure.CHANGE_FORBIDDEN, "Заборона")).status_code == 409
