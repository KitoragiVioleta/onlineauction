package onlineauction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OnlineAuctionEditDeleteTest {
    @TempDir
    Path tempDir;

    @Test
    void editsAndDeletesOnlyAllowedBidsAndReturnsFailureStatusesWithoutChangingData() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        try (Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + tempDir.resolve("edit-delete.db"))) {
            SqliteBidPersistenceService persistence = new SqliteBidPersistenceService(connection);
            persistence.saveBid("lot-1", bid("bid-1", "100.00", 10));
            persistence.saveBid("lot-1", bid("bid-2", "105.00", 20));
            persistence.saveBid("lot-1", bid("bid-3", "110.00", 30));
            Lot lot = new Lot("lot-1", "Вінтажний годинник",
                    new BigDecimal("100.00"), persistence);
            LocalDateTime originalTime = lot.getBids().getFirst().getSubmittedAt();
            JavalinWebServer webServer = new JavalinWebServer();
            try {
                webServer.start(new OnlineAuctionController(lot, new OnlineAuctionWebView()), port);
                HttpClient client = HttpClient.newHttpClient();
                HttpResponse<String> updated = put(client, port, "bid-1",
                        """
                        {"amount":102.00,"bidderId":"bidder-new","bidderName":"Олег"}
                        """);
                BidRecord updatedRecord = persistence.findAllBids().stream()
                        .filter(record -> record.bidId().equals("bid-1"))
                        .findFirst().orElseThrow();
                HttpResponse<String> invalid = put(client, port, "bid-1",
                        """
                        {"amount":0,"bidderId":"bidder-new","bidderName":"Олег"}
                        """);
                HttpResponse<String> highestEdit = put(client, port, "bid-3",
                        """
                        {"amount":120.00,"bidderId":"bidder-3","bidderName":"Учасник 3"}
                        """);
                HttpResponse<String> missingDelete = delete(client, port, "missing");
                HttpResponse<String> highestDelete = delete(client, port, "bid-3");
                HttpResponse<String> deleted = delete(client, port, "bid-1");

                assertEquals(200, updated.statusCode());
                assertTrue(updated.body().contains("Ставку успішно виправлено"));
                assertEquals(400, invalid.statusCode());
                assertEquals(409, highestEdit.statusCode());
                assertEquals(404, missingDelete.statusCode());
                assertEquals(409, highestDelete.statusCode());
                assertEquals(200, deleted.statusCode());
                assertTrue(deleted.body().contains("Ставку успішно видалено"));

                BidRecord unchanged = persistence.findAllBids().stream()
                        .filter(record -> record.bidId().equals("bid-2"))
                        .findFirst().orElseThrow();
                assertEquals(new BigDecimal("102.00"), updatedRecord.amount());
                assertEquals("bidder-new", updatedRecord.bidderId());
                assertEquals(originalTime, updatedRecord.submittedAt());
                assertEquals(new BigDecimal("105.00"), unchanged.amount());
                BidRecord highest = persistence.findAllBids().stream()
                        .filter(record -> record.bidId().equals("bid-3"))
                        .findFirst().orElseThrow();
                assertEquals(new BigDecimal("110.00"), highest.amount());
                assertEquals(List.of("bid-2", "bid-3"), lot.getBids().stream()
                        .map(Bid::getBidId).toList());
                assertFalse(lot.getBids().stream().anyMatch(bid -> bid.getBidId().equals("bid-1")));
                assertEquals(LocalDateTime.of(2026, 12, 1, 10, 30), highest.submittedAt());
                assertEquals(2, persistence.findAllBids().size());
            } finally {
                webServer.stop();
            }
        }
    }

    private static Bid bid(String bidId, String amount, int minute) {
        return new Bid(bidId, new BigDecimal(amount), LocalDateTime.of(2026, 12, 1, 10, minute),
                new Bidder("bidder-" + bidId, "Учасник " + minute));
    }

    private static HttpResponse<String> put(HttpClient client, int port, String bidId, String body)
            throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(
                        "http://localhost:" + port + "/api/onlineauction/" + bidId))
                        .header("Content-Type", "application/json")
                        .PUT(HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> delete(HttpClient client, int port, String bidId) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(
                        "http://localhost:" + port + "/api/onlineauction/" + bidId))
                        .DELETE()
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
