package onlineauction;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class MainOutputRegressionTest {
    @Test
    void preservesTheOriginalSuccessfulStdout() throws IOException {
        byte[] expected = Files.readAllBytes(Path.of("src/test/resources/main-stdout-baseline.txt"));

        assertArrayEquals(expected, MainOutputCapture.captureMainStdout());
    }
}
