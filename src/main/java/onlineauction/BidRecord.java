package onlineauction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

/** Незмінний запис ставки, потрібний для збереження та звіту. */
public record BidRecord(String lotId, BigDecimal amount, LocalDateTime submittedAt,
                        String bidderId, String bidderName) {
    public BidRecord {
        Objects.requireNonNull(lotId, "Ідентифікатор лоту не може бути null");
        Objects.requireNonNull(amount, "Сума ставки не може бути null");
        Objects.requireNonNull(submittedAt, "Час подання не може бути null");
        Objects.requireNonNull(bidderId, "Ідентифікатор учасника не може бути null");
        Objects.requireNonNull(bidderName, "Ім’я учасника не може бути null");
    }

    public static BidRecord from(String lotId, Bid bid) {
        Objects.requireNonNull(bid, "Ставка не може бути null");
        return new BidRecord(lotId, bid.getAmount(), bid.getSubmittedAt(),
                bid.getBidder().getParticipantId(), bid.getBidder().getDisplayName());
    }
}
