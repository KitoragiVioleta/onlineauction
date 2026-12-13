package onlineauction;

/** Абстракція запуску вебсервера без залежності від реалізації. */
public interface WebServer {
    void start(OnlineAuctionController controller, int port);
}
