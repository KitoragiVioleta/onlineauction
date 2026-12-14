from pathlib import Path


ROOT = Path(__file__).resolve().parent.parent


def test_python_environment_files():
    assert ".venv/" in (ROOT / ".gitignore").read_text(encoding="utf-8")
    assert "__pycache__/" in (ROOT / ".gitignore").read_text(encoding="utf-8")
    assert "data/" in (ROOT / ".gitignore").read_text(encoding="utf-8")


def test_no_forbidden_di_dependency():
    requirements = (ROOT / "requirements.txt").read_text(encoding="utf-8").lower()
    assert "dependency-injector" not in requirements
