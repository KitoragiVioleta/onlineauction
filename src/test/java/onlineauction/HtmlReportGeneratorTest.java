package onlineauction;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HtmlReportGeneratorTest {
    @TempDir
    Path tempDir;

    @Test
    void rendersHeadersAndEmptyStateWhenThereAreNoBids() throws Exception {
        Path report = tempDir.resolve("empty.html");
        new HtmlReportGenerator(new StubPersistenceService(List.of())).generate(report);

        String html = Files.readString(report, StandardCharsets.UTF_8);
        assertTrue(html.contains("<th>Лот</th><th>Сума ставки</th><th>Час</th>"
                + "<th>ID учасника</th><th>Учасник</th>"));
        assertTrue(html.contains("Немає прийнятих ставок"));
    }

    @Test
    void rendersBidValuesAsUtf8AndEscapesHtmlSpecialCharacters() throws Exception {
        Path report = tempDir.resolve("bids.html");
        BidRecord record = new BidRecord("lot<&\"", new BigDecimal("123.4500"),
                LocalDateTime.of(2026, 12, 1, 12, 30, 45),
                "bidder<&", "Олена <Андрій> & \"Марія\"");
        new HtmlReportGenerator(new StubPersistenceService(List.of(record))).generate(report);

        String html = Files.readString(report, StandardCharsets.UTF_8);
        assertTrue(html.contains("Лот"));
        assertTrue(html.contains("123.4500"));
        assertTrue(html.contains("2026-12-01T12:30:45"));
        assertTrue(html.contains("lot&lt;&amp;&quot;"));
        assertTrue(html.contains("bidder&lt;&amp;"));
        assertTrue(html.contains("Олена &lt;Андрій&gt; &amp; &quot;Марія&quot;"));
        assertFalse(html.contains("http://"));
        assertFalse(html.contains("https://"));
    }

    @Test
    void reportsWriteFailureWithoutRemovingAnExistingDirectory() throws Exception {
        Path reportPath = Files.createDirectory(tempDir.resolve("report-directory"));

        assertThrows(HtmlReportException.class,
                () -> new HtmlReportGenerator(new StubPersistenceService(List.of())).generate(reportPath));

        assertTrue(Files.isDirectory(reportPath));
    }

    @Test
    void propagatesReadFailureBeforeCreatingAReport() {
        Path report = tempDir.resolve("read-failure.html");
        IBidPersistenceService failingService = new IBidPersistenceService() {
            @Override
            public void clearBids() {
                throw new UnsupportedOperationException();
            }

            @Override
            public void saveBid(String lotId, Bid bid) {
                throw new UnsupportedOperationException();
            }

            @Override
            public List<BidRecord> findAllBids() {
                throw new BidPersistenceException("Помилка читання тесту", null);
            }
        };

        assertThrows(BidPersistenceException.class,
                () -> new HtmlReportGenerator(failingService).generate(report));
        assertFalse(Files.exists(report));
    }

    private record StubPersistenceService(List<BidRecord> records) implements IBidPersistenceService {
        @Override
        public void clearBids() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void saveBid(String lotId, Bid bid) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<BidRecord> findAllBids() {
            return records;
        }
    }
}
