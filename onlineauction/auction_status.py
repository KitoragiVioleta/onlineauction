from enum import Enum


class AuctionStatus(Enum):
    DRAFT = "Чернетка"
    ON_MODERATION = "На модерації"
    REJECTED = "Відхилено"
    ACTIVE = "Активні торги"
    FINISHED_WITH_WINNER = "Завершено з переможцем"
    FINISHED_WITHOUT_WINNER = "Завершено без переможця"
    WITHDRAWN = "Знято"

    def get_label(self):
        return self.value
