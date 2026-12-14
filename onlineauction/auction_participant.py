from abc import ABC


class AuctionParticipant(ABC):
    def __init__(self, participant_id: str, display_name: str, validate: bool = True):
        if validate:
            participant_id = self.require_text(participant_id, "Ідентифікатор учасника")
            display_name = self.require_text(display_name, "Ім'я учасника")
        self.participant_id = participant_id
        self.display_name = display_name

    @property
    def participant_id(self):
        return self._participant_id

    @participant_id.setter
    def participant_id(self, value):
        self._participant_id = value

    @property
    def display_name(self):
        return self._display_name

    @display_name.setter
    def display_name(self, value):
        self._display_name = value

    @staticmethod
    def require_text(value: str, field: str) -> str:
        if value is None or not value.strip():
            raise ValueError(f"{field} не може бути порожнім")
        return value

    def get_role(self) -> str:
        raise NotImplementedError

    def getParticipantId(self):
        return self.participant_id

    def getDisplayName(self):
        return self.display_name


