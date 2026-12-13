package onlineauction;

/** Повідомляє про помилку запуску вебсервера без прив'язки до фреймворку. */
public final class WebServerStartupException extends RuntimeException {
    public WebServerStartupException(String message, Throwable cause) {
        super(message, cause);
    }
}
