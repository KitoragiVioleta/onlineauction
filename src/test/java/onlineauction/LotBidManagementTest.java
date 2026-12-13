package onlineauction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LotBidManagementTest {
    @TempDir
    Path tempDir;

    @Test
    void loadsOnlyTheCurrentLotsBidsFromPersistence() throws Exception {
        try (Connection connection = openConnection("load.db")) {
            SqliteBidPersistenceService service = new SqliteBidPersistenceService(connection);
            service.saveBid("lot-1", bid("bid-1", "100.00", "Андрій"));
            service.saveBid("lot-2", bid("bid-2", "200.00", "Марія"));

            Lot lot = createLot(service);

            assertEquals(List.of("bid-1"), lot.getBids().stream().map(Bid::getBidId).toList());
            assertEquals(List.of("bid-1"), lot.readBids().value().stream().map(BidRecord::bidId).toList());
        }
    }

    @Test
    void rejectsInvalidAndDuplicateAddsWithoutChangingTheModelOrDatabase() throws Exception {
        try (Connection connection = openConnection("add.db")) {
            SqliteBidPersistenceService service = new SqliteBidPersistenceService(connection);
            Lot lot = createLot(service);
            BidOperationResult<BidRecord> invalid = lot.addBid(
                    "bid-1", new BigDecimal("99.00"), "bidder-1", "Андрій");
            BidOperationResult<BidRecord> added = lot.addBid(
                    "bid-1", new BigDecimal("100.00"), "bidder-1", "Андрій");
            BidOperationResult<BidRecord> duplicate = lot.addBid(
                    "bid-1", new BigDecimal("101.00"), "bidder-2", "Марія");

            assertFalse(invalid.successful());
            assertEquals(BidOperationResult.Failure.INVALID_DATA, invalid.failure());
            assertTrue(added.successful());
            assertNotNull(added.value().submittedAt());
            assertFalse(duplicate.successful());
            assertEquals(BidOperationResult.Failure.INVALID_DATA, duplicate.failure());
            assertEquals(1, lot.getBids().size());
            assertEquals(1, service.findAllBids().size());
        }
    }

    @Test
    void editsAndDeletesOnlyNonHighestBidsAndPreservesImmutableFields() throws Exception {
        try (Connection connection = openConnection("edit-delete.db")) {
            SqliteBidPersistenceService service = new SqliteBidPersistenceService(connection);
            Lot lot = createLot(service);
            BidOperationResult<BidRecord> first = lot.addBid(
                    "bid-1", new BigDecimal("100.00"), "bidder-1", "Андрій");
            lot.addBid("bid-2", new BigDecimal("110.00"), "bidder-2", "Марія");
            LocalDateTime originalTime = first.value().submittedAt();

            BidOperationResult<BidRecord> edited = lot.updateBid(
                    "bid-1", new BigDecimal("105.00"), "bidder-3", "Олег");
            BidOperationResult<BidRecord> forbiddenEdit = lot.updateBid(
                    "bid-2", new BigDecimal("115.00"), "bidder-2", "Марія");
            BidOperationResult<BidRecord> forbiddenDelete = lot.deleteBid("bid-2");

            assertTrue(edited.successful());
            assertEquals("bid-1", edited.value().bidId());
            assertEquals(originalTime, edited.value().submittedAt());
            assertEquals("Олег", edited.value().bidderName());
            assertEquals(BidOperationResult.Failure.CHANGE_FORBIDDEN, forbiddenEdit.failure());
            assertEquals(BidOperationResult.Failure.CHANGE_FORBIDDEN, forbiddenDelete.failure());
            assertEquals(2, service.findAllBids().size());

            assertTrue(lot.deleteBid("bid-1").successful());
            assertEquals(List.of("bid-2"), lot.getBids().stream().map(Bid::getBidId).toList());
            assertEquals(List.of("bid-2"), service.findAllBids().stream().map(BidRecord::bidId).toList());
        }
    }

    @Test
    void protectsTheEarlierBidWhenAmountsAreEqual() throws Exception {
        try (Connection connection = openConnection("ties.db")) {
            SqliteBidPersistenceService service = new SqliteBidPersistenceService(connection);
            Lot lot = createLot(service);
            LocalDateTime earlier = LocalDateTime.of(2026, 12, 1, 10, 0);
            Bid first = lot.addBid(new BigDecimal("100.00"), earlier,
                    new Bidder("bidder-1", "Андрій"));
            Bid second = lot.addBid(new BigDecimal("100.00"), earlier.plusMinutes(1),
                    new Bidder("bidder-2", "Марія"));

            assertEquals(first, lot.getHighestBid());
            assertEquals(BidOperationResult.Failure.CHANGE_FORBIDDEN,
                    lot.deleteBid(first.getBidId()).failure());
            assertTrue(lot.deleteBid(second.getBidId()).successful());
            assertEquals(List.of(first.getBidId()), lot.getBids().stream().map(Bid::getBidId).toList());
        }
    }

    private Connection openConnection(String fileName) throws Exception {
        return DriverManager.getConnection("jdbc:sqlite:" + tempDir.resolve(fileName));
    }

    private static Lot createLot(IBidPersistenceService service) {
        return new Lot("lot-1", "Вінтажний годинник", new BigDecimal("100.00"), service);
    }

    private static Bid bid(String bidId, String amount, String bidderName) {
        return new Bid(bidId, new BigDecimal(amount), LocalDateTime.now(),
                new Bidder("bidder-" + bidId, bidderName));
    }
}
