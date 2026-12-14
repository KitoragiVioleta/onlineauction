package onlineauction;

import com.google.inject.CreationException;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.ProvisionException;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;

/** Композиційний корінь локального MVC-вебзастосунку. */
public final class Main {
    private static final int PORT = 8080;

    private Main() {
    }

    public static void main(String[] args) {
        configureConsoleEncoding();
        int exitCode = run();
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    private static void configureConsoleEncoding() {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));
    }

    static int run() {
        if (!isPortAvailable(PORT)) {
            System.err.println("Не вдалося запустити вебсервер на localhost:8080: порт недоступний");
            return 1;
        }

        try {
            Injector injector = Guice.createInjector(new SqliteModule());
            Lot lot = injector.getInstance(LotFactory.class)
                    .createLot("lot-1", "Вінтажний годинник", new BigDecimal("100.00"));
            OnlineAuctionWebView webView = new OnlineAuctionWebView();
            OnlineAuctionController controller = new OnlineAuctionController(lot, webView);
            WebServer webServer = injector.getInstance(WebServer.class);
            webServer.start(controller, PORT);
            System.out.println("Вебсервер запущено: http://localhost:8080/");
            return 0;
        } catch (CreationException exception) {
            System.err.println("Не вдалося налаштувати Google Guice для вебсервера");
            return 1;
        } catch (ProvisionException | BidPersistenceException exception) {
            System.err.println("Не вдалося підготувати базу даних SQLite");
            return 1;
        } catch (WebServerStartupException exception) {
            System.err.println("Не вдалося запустити вебсервер на localhost:8080");
            return 1;
        }
    }

    private static boolean isPortAvailable(int port) {
        try (ServerSocket socket = new ServerSocket()) {
            socket.setReuseAddress(false);
            socket.bind(new InetSocketAddress(InetAddress.getByName("localhost"), port));
            return true;
        } catch (IOException exception) {
            return false;
        }
    }
}
