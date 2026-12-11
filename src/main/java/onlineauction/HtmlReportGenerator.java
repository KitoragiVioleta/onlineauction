package onlineauction;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/** Формує самодостатню HTML-сторінку зі збережених ставок. */
public final class HtmlReportGenerator {
    private final IBidPersistenceService persistenceService;

    public HtmlReportGenerator(IBidPersistenceService persistenceService) {
        this.persistenceService = Objects.requireNonNull(
                persistenceService, "Сервіс збереження ставок не може бути null");
    }

    public void generate(Path reportPath) {
        Objects.requireNonNull(reportPath, "Шлях до HTML-звіту не може бути null");
        List<BidRecord> records = persistenceService.findAllBids();
        try {
            Path parent = reportPath.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(reportPath, StandardCharsets.UTF_8)) {
                writeReport(writer, records);
            }
        } catch (IOException exception) {
            removeIncompleteReport(reportPath, exception);
            throw new HtmlReportException("Не вдалося записати HTML-звіт", exception);
        }
    }

    private static void writeReport(BufferedWriter writer, List<BidRecord> records) throws IOException {
        writer.write("""
                <!DOCTYPE html>
                <html lang="uk">
                <head>
                <meta charset="UTF-8">
                <title>Ставки онлайн-аукціону</title>
                </head>
                <body>
                <h1>Прийняті ставки</h1>
                <table>
                <thead><tr><th>Лот</th><th>Сума ставки</th><th>Час</th><th>ID учасника</th><th>Учасник</th></tr></thead>
                <tbody>
                """);
        if (records.isEmpty()) {
            writer.write("<tr><td colspan=\"5\">Немає прийнятих ставок</td></tr>\n");
        } else {
            for (BidRecord record : records) {
                writer.write("<tr><td>");
                writer.write(escapeHtml(record.lotId()));
                writer.write("</td><td>");
                writer.write(escapeHtml(record.amount().toPlainString()));
                writer.write("</td><td>");
                writer.write(escapeHtml(record.submittedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)));
                writer.write("</td><td>");
                writer.write(escapeHtml(record.bidderId()));
                writer.write("</td><td>");
                writer.write(escapeHtml(record.bidderName()));
                writer.write("</td></tr>\n");
            }
        }
        writer.write("""
                </tbody>
                </table>
                </body>
                </html>
                """);
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static void removeIncompleteReport(Path reportPath, IOException writeFailure) {
        try {
            if (Files.isRegularFile(reportPath)) {
                Files.deleteIfExists(reportPath);
            }
        } catch (IOException cleanupFailure) {
            writeFailure.addSuppressed(cleanupFailure);
        }
    }
}
