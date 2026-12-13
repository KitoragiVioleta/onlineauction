package onlineauction;

import com.google.inject.Inject;
import com.google.inject.assistedinject.Assisted;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Описує лот і зберігає прийняті ставки в порядку додавання. */
public final class Lot {
    private final String lotId;
    private final String description;
    private final BigDecimal startingPrice;
    private final IBidPersistenceService bidPersistenceService;
    private final List<Bid> bids = new ArrayList<>();

    @Inject
    public Lot(@Assisted("lotId") String lotId, @Assisted("description") String description,
               @Assisted BigDecimal startingPrice, IBidPersistenceService bidPersistenceService) {
        this.lotId = requireText(lotId, "Ідентифікатор лоту");
        this.description = requireText(description, "Опис лоту");
        this.startingPrice = requireNonNegative(startingPrice, "Стартова ціна");
        this.bidPersistenceService = Objects.requireNonNull(
                bidPersistenceService, "Сервіс збереження ставок не може бути null");
        loadPersistedBids();
    }

    public String getLotId() {
        return lotId;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getStartingPrice() {
        return startingPrice;
    }

    public synchronized Bid addBid(BigDecimal amount, LocalDateTime submittedAt, Bidder bidder) {
        // Створює та зберігає прийняту ставку.
        Bid bid = new Bid(amount, submittedAt, bidder);
        bidPersistenceService.saveBid(lotId, bid);
        bids.add(bid);
        return bid;
    }

    public synchronized BidOperationResult<List<BidRecord>> readBids() {
        try {
            List<Bid> persistedBids = bidPersistenceService.findAllBids().stream()
                    .filter(record -> lotId.equals(record.lotId()))
                    .map(this::toBid)
                    .toList();
            bids.clear();
            bids.addAll(persistedBids);
            return BidOperationResult.success(
                    persistedBids.isEmpty() ? "Ставок ще немає" : "Список ставок отримано",
                    persistedBids.stream().map(bid -> BidRecord.from(lotId, bid)).toList());
        } catch (BidPersistenceException exception) {
            return BidOperationResult.failure(
                    BidOperationResult.Failure.STORAGE_ERROR,
                    "Не вдалося прочитати збережені ставки");
        }
    }

    public synchronized BidOperationResult<BidRecord> addBid(String bidId, BigDecimal amount,
                                                              String bidderId, String bidderName) {
        String validationMessage = validateBidFields(amount, bidderId, bidderName);
        if (validationMessage != null) {
            return BidOperationResult.failure(BidOperationResult.Failure.INVALID_DATA, validationMessage);
        }
        if (bidId == null || bidId.isBlank()) {
            return BidOperationResult.failure(
                    BidOperationResult.Failure.INVALID_DATA, "Ідентифікатор ставки є обов’язковим");
        }

        try {
            if (bidPersistenceService.bidIdExists(bidId)) {
                return BidOperationResult.failure(
                        BidOperationResult.Failure.INVALID_DATA,
                        "Ставка з таким ідентифікатором уже існує");
            }
            Bid bid = new Bid(bidId, amount, LocalDateTime.now(), new Bidder(bidderId, bidderName));
            bidPersistenceService.saveBid(lotId, bid);
            bids.add(bid);
            return BidOperationResult.success("Ставку успішно додано", BidRecord.from(lotId, bid));
        } catch (BidPersistenceException exception) {
            return BidOperationResult.failure(
                    BidOperationResult.Failure.STORAGE_ERROR, "Не вдалося зберегти ставку");
        }
    }

    public synchronized BidOperationResult<BidRecord> addBid(Bid candidate) {
        if (candidate == null || candidate.getBidder() == null) {
            return BidOperationResult.failure(
                    BidOperationResult.Failure.INVALID_DATA, "Дані ставки є обов’язковими");
        }
        return addBid(candidate.getBidId(), candidate.getAmount(),
                candidate.getBidder().getParticipantId(), candidate.getBidder().getDisplayName());
    }

    public synchronized BidOperationResult<BidRecord> updateBid(String bidId, BigDecimal amount,
                                                                 String bidderId, String bidderName) {
        int bidIndex = findBidIndex(bidId);
        if (bidIndex < 0) {
            return BidOperationResult.failure(
                    BidOperationResult.Failure.NOT_FOUND, "Ставку не знайдено");
        }
        Bid currentBid = bids.get(bidIndex);
        if (currentBid == getHighestBid()) {
            return BidOperationResult.failure(
                    BidOperationResult.Failure.CHANGE_FORBIDDEN,
                    "Найвищу ставку не можна виправити");
        }
        String validationMessage = validateBidFields(amount, bidderId, bidderName);
        if (validationMessage != null) {
            return BidOperationResult.failure(BidOperationResult.Failure.INVALID_DATA, validationMessage);
        }

        Bid updatedBid = new Bid(currentBid.getBidId(), amount, currentBid.getSubmittedAt(),
                new Bidder(bidderId, bidderName));
        try {
            if (!bidPersistenceService.updateBid(bidId, amount, bidderId, bidderName)) {
                return BidOperationResult.failure(
                        BidOperationResult.Failure.NOT_FOUND, "Ставку не знайдено");
            }
            bids.set(bidIndex, updatedBid);
            return BidOperationResult.success("Ставку успішно виправлено", BidRecord.from(lotId, updatedBid));
        } catch (BidPersistenceException exception) {
            return BidOperationResult.failure(
                    BidOperationResult.Failure.STORAGE_ERROR, "Не вдалося виправити ставку");
        }
    }

    public synchronized BidOperationResult<BidRecord> updateBid(String bidId, Bid candidate) {
        if (candidate == null || candidate.getBidder() == null) {
            return BidOperationResult.failure(
                    BidOperationResult.Failure.INVALID_DATA, "Дані ставки є обов’язковими");
        }
        return updateBid(bidId, candidate.getAmount(),
                candidate.getBidder().getParticipantId(), candidate.getBidder().getDisplayName());
    }

    public synchronized BidOperationResult<BidRecord> deleteBid(String bidId) {
        int bidIndex = findBidIndex(bidId);
        if (bidIndex < 0) {
            return BidOperationResult.failure(
                    BidOperationResult.Failure.NOT_FOUND, "Ставку не знайдено");
        }
        Bid bid = bids.get(bidIndex);
        if (bid == getHighestBid()) {
            return BidOperationResult.failure(
                    BidOperationResult.Failure.CHANGE_FORBIDDEN,
                    "Найвищу ставку не можна видалити");
        }

        try {
            if (!bidPersistenceService.deleteBid(bidId)) {
                return BidOperationResult.failure(
                        BidOperationResult.Failure.NOT_FOUND, "Ставку не знайдено");
            }
            bids.remove(bidIndex);
            return BidOperationResult.success("Ставку успішно видалено", BidRecord.from(lotId, bid));
        } catch (BidPersistenceException exception) {
            return BidOperationResult.failure(
                    BidOperationResult.Failure.STORAGE_ERROR, "Не вдалося видалити ставку");
        }
    }

    public synchronized Bid getHighestBid() {
        // Визначає найвищу ставку з детермінованим правилом однакових сум.
        return bids.stream()
                .max((left, right) -> {
                    int amountComparison = left.getAmount().compareTo(right.getAmount());
                    if (amountComparison != 0) {
                        return amountComparison;
                    }
                    int timeComparison = right.getSubmittedAt().compareTo(left.getSubmittedAt());
                    return timeComparison != 0 ? timeComparison : Integer.compare(bids.indexOf(right), bids.indexOf(left));
                })
                .orElse(null);
    }

    public synchronized List<Bid> getBids() {
        return Collections.unmodifiableList(bids);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " не може бути порожнім");
        }
        return value;
    }

    private static BigDecimal requireNonNegative(BigDecimal value, String field) {
        Objects.requireNonNull(value, field + " не може бути null");
        if (value.signum() < 0) {
            throw new IllegalArgumentException(field + " не може бути від'ємною");
        }
        return value;
    }

    private void loadPersistedBids() {
        List<Bid> persistedBids = bidPersistenceService.findAllBids().stream()
                .filter(record -> lotId.equals(record.lotId()))
                .map(this::toBid)
                .toList();
        bids.addAll(persistedBids);
    }

    private Bid toBid(BidRecord record) {
        return new Bid(record.bidId(), record.amount(), record.submittedAt(),
                new Bidder(record.bidderId(), record.bidderName()));
    }

    private int findBidIndex(String bidId) {
        if (bidId == null || bidId.isBlank()) {
            return -1;
        }
        for (int index = 0; index < bids.size(); index++) {
            if (bids.get(index).getBidId().equals(bidId)) {
                return index;
            }
        }
        return -1;
    }

    private String validateBidFields(BigDecimal amount, String bidderId, String bidderName) {
        if (bidderId == null || bidderId.isBlank()) {
            return "Ідентифікатор учасника є обов’язковим";
        }
        if (bidderName == null || bidderName.isBlank()) {
            return "Ім’я учасника є обов’язковим";
        }
        if (amount == null || amount.signum() <= 0) {
            return "Сума ставки має бути додатним числом";
        }
        if (amount.compareTo(startingPrice) < 0) {
            return "Сума ставки не може бути нижчою за стартову ціну лоту";
        }
        return null;
    }
}
