package onlineauction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/** Незмінна модель прийнятої ставки. */
public final class Bid {
    private final String bidId;
    private final BigDecimal amount;
    private final LocalDateTime submittedAt;
    private final Bidder bidder;

    public Bid(BigDecimal amount, LocalDateTime submittedAt, Bidder bidder) {
        this(UUID.randomUUID().toString(), amount, submittedAt, bidder);
    }

    public Bid(String bidId, BigDecimal amount, LocalDateTime submittedAt, Bidder bidder) {
        this(bidId, amount, submittedAt, bidder, true);
    }

    private Bid(String bidId, BigDecimal amount, LocalDateTime submittedAt, Bidder bidder, boolean validate) {
        this.bidId = validate ? requireText(bidId, "Ідентифікатор ставки") : bidId;
        this.amount = validate ? requireNonNegative(amount, "Сума ставки") : amount;
        this.submittedAt = validate
                ? Objects.requireNonNull(submittedAt, "Час ставки не може бути null") : submittedAt;
        this.bidder = validate
                ? Objects.requireNonNull(bidder, "Учасник ставки не може бути null") : bidder;
    }

    static Bid request(String bidId, BigDecimal amount, String bidderId, String bidderName) {
        return new Bid(bidId, amount, null, Bidder.request(bidderId, bidderName), false);
    }

    public String getBidId() {
        return bidId;
    }

    public BigDecimal getAmount() {
        // Повертає суму ставки.
        return amount;
    }

    public LocalDateTime getSubmittedAt() {
        // Повертає час подання ставки.
        return submittedAt;
    }

    public Bidder getBidder() {
        // Повертає учасника, який подав ставку.
        return bidder;
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " не може бути null");
        if (value.signum() < 0) {
            throw new IllegalArgumentException(field + " не може бути від'ємною");
        }
        return value;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " не може бути порожнім");
        }
        return value;
    }
}
