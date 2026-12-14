from onlineauction.flask_web_server import FlaskWebServer


def test_static_assets_are_served(persistence):
    server = FlaskWebServer()
    server.controller = object()
    server.register_routes(object())
    client = server.app.test_client()
    assert client.get("/").status_code == 200
    assert client.get("/script.js").status_code == 200
    assert client.get("/style.css").status_code == 200
