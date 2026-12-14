import pytest

from onlineauction.bid_operation_result import BidOperationResult, Failure


def test_success_result():
    result = BidOperationResult.success("Ок", 1)
    assert result.successful
    assert result.failure == Failure.NONE


def test_failure_requires_reason():
    with pytest.raises(ValueError):
        BidOperationResult(False, Failure.NONE, "Помилка")

    result = BidOperationResult.failure(Failure.INVALID_DATA, "Невалідно")
    assert not result.successful
