package onlineauction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SqliteBidPersistenceServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void storesBidFieldsAndKeepsDuplicateBidObjectsAsSeparateRows() throws Exception {
        Path database = tempDir.resolve("bids.db");
        Bidder bidder = new Bidder("bidder-1", "Андрій");
        BigDecimal amount = new BigDecimal("123.4500");
        LocalDateTime submittedAt = LocalDateTime.of(2026, 12, 1, 12, 30, 45, 123_000_000);
        Bid first = new Bid("bid-1", amount, submittedAt, bidder);
        Bid second = new Bid("bid-2", amount, submittedAt, bidder);

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database)) {
            SqliteBidPersistenceService service = new SqliteBidPersistenceService(connection);
            service.saveBid("lot-1", first);
            service.saveBid("lot-1", second);

            assertEquals(List.of(
                    new BidRecord("bid-1", "lot-1", amount, submittedAt, "bidder-1", "Андрій"),
                    new BidRecord("bid-2", "lot-1", amount, submittedAt, "bidder-1", "Андрій")),
                    service.findAllBids());
        }
    }

    @Test
    void clearsRowsWithoutDeletingTheDatabaseFile() throws Exception {
        Path database = tempDir.resolve("bids.db");
        Bid bid = new Bid(new BigDecimal("10.00"),
                LocalDateTime.of(2026, 12, 1, 10, 0), new Bidder("bidder-2", "Марія"));

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database)) {
            SqliteBidPersistenceService service = new SqliteBidPersistenceService(connection);
            service.saveBid("lot-2", bid);
            service.clearBids();

            assertEquals(List.of(), service.findAllBids());
            assertTrue(Files.exists(database));
        }
    }

    @Test
    void updatesAndDeletesBidsByIdentifier() throws Exception {
        Path database = tempDir.resolve("bids.db");
        Bid bid = new Bid("bid-1", new BigDecimal("10.00"),
                LocalDateTime.of(2026, 12, 1, 10, 0), new Bidder("bidder-1", "Марія"));

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database)) {
            SqliteBidPersistenceService service = new SqliteBidPersistenceService(connection);
            service.saveBid("lot-1", bid);

            assertTrue(service.bidIdExists("bid-1"));
            assertTrue(service.updateBid("bid-1", new BigDecimal("20.00"), "bidder-2", "Олег"));
            assertEquals(new BigDecimal("20.00"), service.findAllBids().getFirst().amount());
            assertEquals("Олег", service.findAllBids().getFirst().bidderName());
            assertTrue(service.deleteBid("bid-1"));
            assertFalse(service.deleteBid("bid-1"));
            assertEquals(List.of(), service.findAllBids());
        }
    }

    @Test
    void enforcesUniqueBidIdentifiersInTheDatabase() throws Exception {
        Path database = tempDir.resolve("unique.db");
        Bid first = new Bid("bid-unique", new BigDecimal("10.00"),
                LocalDateTime.of(2026, 12, 1, 10, 0), new Bidder("bidder-1", "Марія"));
        Bid duplicate = new Bid("bid-unique", new BigDecimal("11.00"),
                LocalDateTime.of(2026, 12, 1, 11, 0), new Bidder("bidder-2", "Олег"));

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database)) {
            SqliteBidPersistenceService service = new SqliteBidPersistenceService(connection);
            service.saveBid("lot-1", first);

            assertThrows(BidPersistenceException.class, () -> service.saveBid("lot-1", duplicate));
            assertEquals(1, service.findAllBids().size());
        }
    }

    @Test
    void migratesLegacyTableAndRemovesRowsWithoutIdentifiers() throws Exception {
        Path database = tempDir.resolve("legacy.db");
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database)) {
            connection.createStatement().execute("""
                    CREATE TABLE bids (
                        row_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        lot_id TEXT NOT NULL,
                        amount TEXT NOT NULL,
                        submitted_at TEXT NOT NULL,
                        bidder_id TEXT NOT NULL,
                        bidder_name TEXT NOT NULL
                    )
                    """);
            connection.createStatement().executeUpdate("""
                    INSERT INTO bids (lot_id, amount, submitted_at, bidder_id, bidder_name)
                    VALUES ('lot-1', '10.00', '2026-12-01T10:00', 'bidder-1', 'Марія')
                    """);

            SqliteBidPersistenceService service = new SqliteBidPersistenceService(connection);

            assertEquals(List.of(), service.findAllBids());
            service.saveBid("lot-1", new Bid("bid-new", new BigDecimal("11.00"),
                    LocalDateTime.of(2026, 12, 1, 11, 0), new Bidder("bidder-2", "Олег")));
            assertEquals("bid-new", service.findAllBids().getFirst().bidId());
        }
    }
}
