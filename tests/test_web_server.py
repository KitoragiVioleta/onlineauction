from onlineauction.flask_web_server import FlaskWebServer


def test_flask_server_exposes_test_app():
    server = FlaskWebServer()
    assert server.app is not None
