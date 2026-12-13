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
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OnlineAuctionAddBidTest {
    @TempDir
    Path tempDir;

    @Test
    void acceptsValidBidAndRejectsInvalidOrDuplicateDataWithoutPartialChanges() throws Exception {
        int port;
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
        try (Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + tempDir.resolve("add.db"))) {
            SqliteBidPersistenceService persistence = new SqliteBidPersistenceService(connection);
            Lot lot = new Lot("lot-1", "Вінтажний годинник",
                    new BigDecimal("100.00"), persistence);
            JavalinWebServer webServer = new JavalinWebServer();
            try {
                webServer.start(new OnlineAuctionController(lot, new OnlineAuctionWebView()), port);
                HttpClient client = HttpClient.newHttpClient();
                HttpResponse<String> added = post(client, port,
                        """
                        {"bidId":"bid-1","amount":125.00,"bidderId":"bidder-1","bidderName":"Олена"}
                        """);
                HttpResponse<String> duplicate = post(client, port,
                        """
                        {"bidId":"bid-1","amount":130.00,"bidderId":"bidder-2","bidderName":"Марія"}
                        """);
                HttpResponse<String> belowMinimum = post(client, port,
                        """
                        {"bidId":"bid-2","amount":99.00,"bidderId":"bidder-2","bidderName":"Марія"}
                        """);
                HttpResponse<String> missingName = post(client, port,
                        """
                        {"bidId":"bid-3","amount":130.00,"bidderId":"bidder-3","bidderName":" "}
                        """);
                HttpResponse<String> wrongAmountType = post(client, port,
                        """
                        {"bidId":"bid-4","amount":"130.00","bidderId":"bidder-4","bidderName":"Іван"}
                        """);
                HttpResponse<String> malformed = post(client, port, "{");

                assertEquals(201, added.statusCode());
                assertTrue(added.body().contains("Ставку успішно додано"));
                assertEquals(400, duplicate.statusCode());
                assertEquals(400, belowMinimum.statusCode());
                assertEquals(400, missingName.statusCode());
                assertEquals(400, wrongAmountType.statusCode());
                assertEquals(400, malformed.statusCode());
                assertEquals(1, persistence.findAllBids().size());
                assertEquals(1, lot.getBids().size());
                assertEquals("bid-1", persistence.findAllBids().getFirst().bidId());
                assertTrue(persistence.findAllBids().getFirst().submittedAt().toString().contains("T"));
                assertFalse(added.body().contains("row_id"));
                assertEquals(List.of("bid-1"), lot.readBids().value().stream()
                        .map(BidRecord::bidId).toList());
            } finally {
                webServer.stop();
            }
        }
    }

    private static HttpResponse<String> post(HttpClient client, int port, String body) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(
                        "http://localhost:" + port + "/api/onlineauction"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
