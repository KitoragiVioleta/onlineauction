package onlineauction;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Перетворює результати моделі на HTTP-статус і дані відповіді. */
public final class OnlineAuctionWebView {
    public OnlineAuctionWebResponse read(BidOperationResult<List<BidRecord>> result) {
        Objects.requireNonNull(result, "Результат читання не може бути null");
        if (!result.successful()) {
            return failureResponse(result);
        }
        List<BidView> bids = result.value().stream()
                .map(bid -> new BidView(bid.bidId(), bid.amount(), bid.submittedAt().toString(),
                        bid.bidderId(), bid.bidderName()))
                .toList();
        return new OnlineAuctionWebResponse(200, bids);
    }

    public OnlineAuctionWebResponse added(BidOperationResult<BidRecord> result) {
        return mutationResponse(result, 201);
    }

    public OnlineAuctionWebResponse updated(BidOperationResult<BidRecord> result) {
        return mutationResponse(result, 200);
    }

    public OnlineAuctionWebResponse deleted(BidOperationResult<BidRecord> result) {
        return mutationResponse(result, 200);
    }

    public OnlineAuctionWebResponse invalidRequest() {
        return messageResponse(400, "Запит має містити коректні дані у форматі JSON");
    }

    private OnlineAuctionWebResponse mutationResponse(BidOperationResult<BidRecord> result, int successStatus) {
        Objects.requireNonNull(result, "Результат операції не може бути null");
        if (result.successful()) {
            return messageResponse(successStatus, result.message());
        }
        return failureResponse(result);
    }

    private OnlineAuctionWebResponse failureResponse(BidOperationResult<?> result) {
        return switch (result.failure()) {
            case INVALID_DATA -> messageResponse(400, result.message());
            case NOT_FOUND -> messageResponse(404, result.message());
            case CHANGE_FORBIDDEN -> messageResponse(409, result.message());
            case STORAGE_ERROR -> messageResponse(500, result.message());
            case NONE -> throw new IllegalArgumentException("Успішний результат не є відмовою");
        };
    }

    private OnlineAuctionWebResponse messageResponse(int status, String message) {
        return new OnlineAuctionWebResponse(status, new Message(message));
    }

    public record BidView(String bidId, BigDecimal amount, String submittedAt,
                          String bidderId, String bidderName) {
    }

    public record Message(String message) {
    }
}
