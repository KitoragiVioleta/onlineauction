from enum import Enum
from typing import Generic, TypeVar

T = TypeVar("T")


class Failure(Enum):
    NONE = "NONE"
    INVALID_DATA = "INVALID_DATA"
    NOT_FOUND = "NOT_FOUND"
    CHANGE_FORBIDDEN = "CHANGE_FORBIDDEN"
    STORAGE_ERROR = "STORAGE_ERROR"


class BidOperationResult(Generic[T]):
    def __init__(self, successful: bool, failure: Failure, message: str, value: T = None):
        if failure is None:
            raise ValueError("Причина результату не може бути null")
        if message is None:
            raise ValueError("Повідомлення результату не може бути null")
        if successful and failure != Failure.NONE:
            raise ValueError("Успішний результат не може мати причину відмови")
        if not successful and failure == Failure.NONE:
            raise ValueError("Відмова повинна мати причину")
        self.successful = successful
        self.failure = failure
        self.message = message
        self.value = value

    @staticmethod
    def success(message: str, value=None):
        return BidOperationResult(True, Failure.NONE, message, value)

    @staticmethod
    def failure(failure: Failure, message: str):
        if failure == Failure.NONE:
            raise ValueError("Причина відмови не може бути NONE")
        return BidOperationResult(False, failure, message, None)
