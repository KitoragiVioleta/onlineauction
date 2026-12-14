package onlineauction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Duration;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainStartupTest {
    @TempDir
    Path tempDir;

    @Test
    void startsTheWebServerWithoutCreatingDemonstrationBids() throws Exception {
        try (ServerSocket availability = reservePort()) {
            assumeTrue(availability != null, "Порт 8080 зайнятий іншим процесом");
            availability.close();
            Path output = tempDir.resolve("server.log");
            Process process = startMain(tempDir, output);
            try {
                HttpResponse<String> page = waitForPage(process);
                assertEquals(200, page.statusCode());
                assertTrue(page.body().contains("Онлайн-аукціон"));
                HttpResponse<String> bids = HttpClient.newHttpClient().send(
                        HttpRequest.newBuilder(URI.create("http://localhost:8080/api/onlineauction"))
                                .timeout(Duration.ofSeconds(2)).GET().build(),
                        HttpResponse.BodyHandlers.ofString());
                assertEquals("[]", bids.body());
            } finally {
                stop(process);
            }

            String log = new String(Files.readAllBytes(output), StandardCharsets.UTF_8);
            assertTrue(log.contains("Вебсервер запущено: http://localhost:8080/"), log);
            assertFalse(log.contains("Основний сценарій"));
            assertFalse(Files.exists(tempDir.resolve("target").resolve("auction-bids.html")));
        }
    }

    @Test
    void reportsAnOccupiedPortAndDoesNotChangeTheExistingDatabase() throws Exception {
        Path database = tempDir.resolve("target").resolve("onlineauction.db");
        Files.createDirectories(database.getParent());
        seedDatabase(database);
        Path output = tempDir.resolve("port-error.log");

        try (ServerSocket occupiedPort = reservePort()) {
            assumeTrue(occupiedPort != null, "Порт 8080 уже зайнятий іншим процесом");
            Process process = startMain(tempDir, output);
            assertTrue(process.waitFor(10, TimeUnit.SECONDS), "Процес із зайнятим портом не завершився");

            String log = new String(Files.readAllBytes(output), StandardCharsets.UTF_8);
            assertTrue(process.exitValue() != 0);
            assertTrue(log.contains("Не вдалося запустити вебсервер на localhost:8080"), log);
            assertEquals(1, countRows(database));
            assertEquals("preserve-me", readBidId(database));
        }
    }

    private static ServerSocket reservePort() {
        try {
            ServerSocket socket = new ServerSocket();
            socket.setReuseAddress(false);
            socket.bind(new InetSocketAddress("localhost", 8080));
            return socket;
        } catch (IOException exception) {
            return null;
        }
    }

    private static Process startMain(Path workingDirectory, Path output) throws IOException {
        String executable = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
        String javaExecutable = Path.of(System.getProperty("java.home"), "bin", executable).toString();
        String classPath = System.getProperty("surefire.test.class.path",
                System.getProperty("java.class.path"));
        return new ProcessBuilder(javaExecutable, "-Dfile.encoding=UTF-8", "-cp", classPath, "onlineauction.Main")
                .directory(workingDirectory.toFile())
                .redirectErrorStream(true)
                .redirectOutput(output.toFile())
                .start();
    }

    private static HttpResponse<String> waitForPage(Process process) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:8080/"))
                .timeout(Duration.ofMillis(500))
                .GET().build();
        long deadline = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (System.nanoTime() < deadline && process.isAlive()) {
            try {
                return client.send(request, HttpResponse.BodyHandlers.ofString());
            } catch (IOException exception) {
                Thread.sleep(100);
            }
        }
        throw new AssertionError("Вебсервер не почав відповідати вчасно");
    }

    private static void stop(Process process) throws InterruptedException {
        process.destroy();
        if (!process.waitFor(5, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            process.waitFor(5, TimeUnit.SECONDS);
        }
    }

    private static void seedDatabase(Path database) throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
             Statement statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE bids (
                        row_id INTEGER PRIMARY KEY AUTOINCREMENT,
                        bid_id TEXT,
                        lot_id TEXT NOT NULL,
                        amount TEXT NOT NULL,
                        submitted_at TEXT NOT NULL,
                        bidder_id TEXT NOT NULL,
                        bidder_name TEXT NOT NULL
                    )
                    """);
            statement.executeUpdate("""
                    INSERT INTO bids (bid_id, lot_id, amount, submitted_at, bidder_id, bidder_name)
                    VALUES ('preserve-me', 'lot-1', '120.00', '2026-12-01T10:00',
                            'bidder-1', 'Олена')
                    """);
        }
    }

    private static long countRows(Path database) throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM bids")) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }

    private static String readBidId(Path database) throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database);
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT bid_id FROM bids")) {
            resultSet.next();
            return resultSet.getString(1);
        }
    }
}
