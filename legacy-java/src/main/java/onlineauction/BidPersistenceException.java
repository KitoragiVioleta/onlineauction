package onlineauction;

/** Повідомляє про помилку збереження або читання ставок. */
public final class BidPersistenceException extends RuntimeException {
    public BidPersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
