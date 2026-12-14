from onlineauction.main import is_port_available


def test_port_check():
    assert isinstance(is_port_available(18080), bool)
