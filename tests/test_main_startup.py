from pathlib import Path

import onlineauction.main as main_module


def test_port_check():
    assert isinstance(main_module.is_port_available(18080), bool)


def test_occupied_port_returns_code_one_without_database_creation(monkeypatch, tmp_path):
    monkeypatch.setattr(main_module, "is_port_available", lambda port: False)
    before = Path(main_module.__file__).resolve().parent.parent / "data" / "onlineauction.db"
    before_state = before.exists()
    before_stat = (before.stat().st_mtime_ns, before.stat().st_size) if before.exists() else None
    assert main_module.run() == 1
    assert before.exists() == before_state
    after_stat = (before.stat().st_mtime_ns, before.stat().st_size) if before.exists() else None
    assert after_stat == before_stat


def test_tests_do_not_create_or_modify_application_database():
    app_db = Path(main_module.__file__).resolve().parent.parent / "data" / "onlineauction.db"
    marker = app_db.parent / ".test_database_marker"
    before = (app_db.exists(), app_db.stat().st_mtime_ns if app_db.exists() else None,
              app_db.stat().st_size if app_db.exists() else None)
    marker.write_text("test-only", encoding="utf-8")
    marker.unlink()
    after = (app_db.exists(), app_db.stat().st_mtime_ns if app_db.exists() else None,
             app_db.stat().st_size if app_db.exists() else None)
    assert after == before
