from typing import Protocol


class ITradingRules(Protocol):
    def can_perform(self, lot) -> bool: ...
