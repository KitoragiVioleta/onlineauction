package onlineauction;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OnlineAuctionReadWebTest {
    @TempDir
    Path tempDir;

    @Test
    void servesThePageAndReturnsAnEmptyJsonArrayForAnEmptyDatabase() throws Exception {
        int port;
        try (ServerSocket portSocket = new ServerSocket(0)) {
            port = portSocket.getLocalPort();
        }
        try (Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + tempDir.resolve("read.db"))) {
            SqliteBidPersistenceService persistence = new SqliteBidPersistenceService(connection);
            Lot lot = new Lot("lot-1", "Вінтажний годинник",
                    new BigDecimal("100.00"), persistence);
            JavalinWebServer webServer = new JavalinWebServer();
            try {
                webServer.start(new OnlineAuctionController(lot, new OnlineAuctionWebView()), port);
                HttpClient client = HttpClient.newHttpClient();
                HttpResponse<String> page = client.send(
                        HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/")).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                HttpResponse<String> bids = client.send(
                        HttpRequest.newBuilder(URI.create(
                                "http://localhost:" + port + "/api/onlineauction")).GET().build(),
                        HttpResponse.BodyHandlers.ofString());

                assertEquals(200, page.statusCode());
                assertTrue(page.body().contains("Онлайн-аукціон"));
                assertEquals(200, bids.statusCode());
                assertEquals("[]", bids.body());

                persistence.saveBid("lot-1", new Bid("bid-001", new BigDecimal("125.00"),
                        LocalDateTime.of(2026, 12, 13, 10, 15, 30),
                        new Bidder("bidder-001", "Олена")));
                HttpResponse<String> populatedBids = client.send(
                        HttpRequest.newBuilder(URI.create(
                                "http://localhost:" + port + "/api/onlineauction")).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                assertEquals(200, populatedBids.statusCode());
                assertTrue(populatedBids.body().contains("\"bidId\":\"bid-001\""));
                assertTrue(populatedBids.body().contains("\"amount\":125.00"));
                assertTrue(populatedBids.body().contains("\"submittedAt\":\"2026-12-13T10:15:30\""));
                assertTrue(populatedBids.body().contains("\"bidderId\":\"bidder-001\""));
                assertTrue(populatedBids.body().contains("\"bidderName\":\"Олена\""));
            } finally {
                webServer.stop();
            }
        }
    }
}
