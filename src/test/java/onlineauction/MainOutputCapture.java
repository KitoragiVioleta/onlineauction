package onlineauction;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

final class MainOutputCapture {
    private static final Path BASELINE_PATH = Path.of("src/test/resources/main-stdout-baseline.txt");

    private MainOutputCapture() {
    }

    static byte[] captureMainStdout() {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (PrintStream capturedOut = new PrintStream(output, true, StandardCharsets.UTF_8)) {
            System.setOut(capturedOut);
            Main.main(new String[0]);
            capturedOut.flush();
            return output.toByteArray();
        } finally {
            System.setOut(originalOut);
        }
    }

    public static void main(String[] args) throws IOException {
        Files.createDirectories(BASELINE_PATH.getParent());
        Files.write(BASELINE_PATH, captureMainStdout());
    }
}
