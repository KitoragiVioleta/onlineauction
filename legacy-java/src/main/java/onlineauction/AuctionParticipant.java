package onlineauction;

import java.util.Objects;

/** Базова ідентичність ролі учасника аукціону. */
public abstract class AuctionParticipant {
    private final String participantId;
    private final String displayName;

    protected AuctionParticipant(String participantId, String displayName) {
        this(participantId, displayName, true);
    }

    protected AuctionParticipant(String participantId, String displayName, boolean validate) {
        this.participantId = validate
                ? requireText(participantId, "Ідентифікатор учасника") : participantId;
        this.displayName = validate
                ? requireText(displayName, "Ім'я учасника") : displayName;
    }

    public String getParticipantId() {
        return participantId;
    }

    public abstract String getRole();

    /** Повертає ім'я, яке показується в повідомленнях. */
    public final String getDisplayName() {
        return displayName;
    }

    protected static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " не може бути порожнім");
        }
        return value;
    }

    protected static <T> T requireNonNull(T value, String field) {
        return Objects.requireNonNull(value, field + " не може бути null");
    }
}
