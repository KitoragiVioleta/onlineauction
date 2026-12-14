import pytest

from onlineauction.acquiring_service import AcquiringService


def test_merchant_id_is_required():
    with pytest.raises(ValueError):
        AcquiringService("")
