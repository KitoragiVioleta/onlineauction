from dataclasses import dataclass
from typing import Any


@dataclass(frozen=True)
class OnlineAuctionWebResponse:
    status_code: int
    body: Any
