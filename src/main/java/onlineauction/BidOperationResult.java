package onlineauction;

import java.util.Objects;

/** Результат модельної операції без залежності від HTTP. */
public record BidOperationResult<T>(boolean successful, Failure failure, String message, T value) {
    public BidOperationResult {
        Objects.requireNonNull(failure, "Причина результату не може бути null");
        Objects.requireNonNull(message, "Повідомлення результату не може бути null");
        if (successful && failure != Failure.NONE) {
            throw new IllegalArgumentException("Успішний результат не може мати причину відмови");
        }
        if (!successful && failure == Failure.NONE) {
            throw new IllegalArgumentException("Відмова повинна мати причину");
        }
    }

    public static <T> BidOperationResult<T> success(String message, T value) {
        return new BidOperationResult<>(true, Failure.NONE, message, value);
    }

    public static <T> BidOperationResult<T> failure(Failure failure, String message) {
        if (failure == Failure.NONE) {
            throw new IllegalArgumentException("Причина відмови не може бути NONE");
        }
        return new BidOperationResult<>(false, failure, message, null);
    }

    public enum Failure {
        NONE,
        INVALID_DATA,
        NOT_FOUND,
        CHANGE_FORBIDDEN,
        STORAGE_ERROR
    }
}
