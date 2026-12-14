import socket
import sqlite3
import sys
from decimal import Decimal
from pathlib import Path

from .flask_web_server import FlaskWebServer
from .lot import Lot
from .sqlite_bid_persistence_service import SqliteBidPersistenceService
from .online_auction_controller import OnlineAuctionController
from .online_auction_web_view import OnlineAuctionWebView
from .web_server_startup_exception import WebServerStartupException

PORT = 8080


def configure_console_encoding():
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    if hasattr(sys.stderr, "reconfigure"):
        sys.stderr.reconfigure(encoding="utf-8")


def is_port_available(port: int) -> bool:
    sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    try:
        sock.bind(("127.0.0.1", port))
        return True
    except OSError:
        return False
    finally:
        sock.close()


def run():
    configure_console_encoding()
    if not is_port_available(PORT):
        print("Не вдалося запустити вебсервер на localhost:8080: порт недоступний", file=sys.stderr)
        return 1

    try:
        data_directory = Path(__file__).resolve().parent.parent / "data"
        data_directory.mkdir(parents=True, exist_ok=True)
        connection = sqlite3.connect(str(data_directory / "onlineauction.db"), check_same_thread=False)
        persistence = SqliteBidPersistenceService(connection)
        lot = Lot("lot-1", "Вінтажний годинник", Decimal("100.00"), persistence)
        view = OnlineAuctionWebView()
        controller = OnlineAuctionController(lot, view)
        web_server = FlaskWebServer()
        web_server.bind(controller, PORT)
        print("Вебсервер запущено: http://localhost:8080/")
        web_server.serve()
        return 0
    except sqlite3.Error:
        print("Не вдалося підготувати базу даних SQLite", file=sys.stderr)
        return 1
    except WebServerStartupException:
        print("Не вдалося запустити вебсервер на localhost:8080", file=sys.stderr)
        return 1


def main():
    code = run()
    if code != 0:
        raise SystemExit(code)


if __name__ == "__main__":
    main()
