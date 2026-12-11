package onlineauction;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
        Bid first = new Bid(amount, submittedAt, bidder);
        Bid second = new Bid(amount, submittedAt, bidder);

        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database)) {
            SqliteBidPersistenceService service = new SqliteBidPersistenceService(connection);
            service.saveBid("lot-1", first);
            service.saveBid("lot-1", second);

            assertEquals(List.of(
                    new BidRecord("lot-1", amount, submittedAt, "bidder-1", "Андрій"),
                    new BidRecord("lot-1", amount, submittedAt, "bidder-1", "Андрій")),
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
}
