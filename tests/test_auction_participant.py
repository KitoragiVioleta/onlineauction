import pytest

from onlineauction.bidder import Bidder
from onlineauction.seller import Seller


def test_participant_requires_non_empty_id():
    with pytest.raises(ValueError):
        Bidder("", "Олена")


def test_participant_requires_non_empty_name():
    with pytest.raises(ValueError):
        Seller("s", "")
