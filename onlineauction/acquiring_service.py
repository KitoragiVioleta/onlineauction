from typing import Protocol


class IAcquiringService(Protocol):
    def charge(self, bidder, amount) -> None: ...


class AcquiringService:
    def __init__(self, merchant_id: str = "merchant-1"):
        if merchant_id is None or not merchant_id.strip():
            raise ValueError("Ідентифікатор еквайра не може бути порожнім")
        self.merchant_id = merchant_id

    def charge(self, bidder, amount) -> None:
        print(f"Еквайринг: списання {amount} для переможця {bidder.display_name}")
