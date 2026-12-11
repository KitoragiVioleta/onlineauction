package onlineauction;

/** Повідомляє про помилку запису HTML-звіту. */
public final class HtmlReportException extends RuntimeException {
    public HtmlReportException(String message, Throwable cause) {
        super(message, cause);
    }
}
