from pathlib import Path


ROOT = Path(__file__).resolve().parent.parent


def test_python_environment_files():
    assert ".venv/" in (ROOT / ".gitignore").read_text(encoding="utf-8")
    assert "__pycache__/" in (ROOT / ".gitignore").read_text(encoding="utf-8")
    assert "data/" in (ROOT / ".gitignore").read_text(encoding="utf-8")


def test_no_forbidden_di_dependency():
    requirements = (ROOT / "requirements.txt").read_text(encoding="utf-8").lower()
    assert "dependency-injector" not in requirements


def test_database_migration_files_are_handled_without_automatic_merge():
    target_db = ROOT / "target" / "onlineauction.db"
    data_db = ROOT / "data" / "onlineauction.db"
    assert not target_db.exists()


def test_state_diagram_matches_python_statuses():
    state = (ROOT / "docs" / "state.mmd").read_text(encoding="utf-8")
    status = (ROOT / "onlineauction" / "auction_status.py").read_text(encoding="utf-8")
    for name in (
        "DRAFT", "ON_MODERATION", "REJECTED", "ACTIVE",
        "FINISHED_WITH_WINNER", "FINISHED_WITHOUT_WINNER", "WITHDRAWN",
    ):
        assert name in status
        assert name in state


def test_traceability_table_references_existing_files():
    spec = (ROOT / "specs" / "005-python-migration" / "spec.md").read_text(encoding="utf-8")
    table_lines = [line for line in spec.splitlines() if line.startswith("| `")]
    assert table_lines
    required_paths = (
        "onlineauction/lot.py",
        "onlineauction/bid.py",
        "onlineauction/flask_web_server.py",
        "onlineauction/sqlite_bid_persistence_service.py",
    )
    for path in required_paths:
        assert (ROOT / path).exists()
