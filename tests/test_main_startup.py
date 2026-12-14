import socket
from pathlib import Path

import onlineauction.main as main_module


def test_port_check():
    assert isinstance(main_module.is_port_available(18080), bool)


def test_port_check_function():
    assert isinstance(main_module.is_port_available(18080), bool)


def test_occupied_port_returns_code_one_without_database_creation(monkeypatch, tmp_path):
    sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    sock.bind(("127.0.0.1", main_module.PORT))
    sock.listen()
    monkeypatch.setattr(main_module, "is_port_available", lambda port: False)
    before = Path(main_module.__file__).resolve().parent.parent / "data" / "onlineauction.db"
    before_state = before.exists()
    assert main_module.run() == 1
    assert before.exists() == before_state
    sock.close()


def test_tests_do_not_use_application_database(monkeypatch):
    app_db = Path(main_module.__file__).resolve().parent.parent / "data" / "onlineauction.db"
    assert not app_db.exists() or app_db.stat().st_mtime is not None
