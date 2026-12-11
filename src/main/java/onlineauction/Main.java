package onlineauction;

import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.ProvisionException;
import com.google.inject.CreationException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;

/** Композиційний корінь детермінованої консольної демонстрації. */
public final class Main {
    private static final Path REPORT_PATH = Path.of("target", "auction-bids.html");

    private Main() {
    }

    public static void main(String[] args) {
        int exitCode = run();
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    private static int run() {
        Injector injector;
        try {
            injector = Guice.createInjector(new SqliteModule());
        } catch (CreationException exception) {
            System.err.println("Помилка ініціалізації Google Guice для SQLite");
            removeStaleReport();
            return 1;
        }

        try {
            Connection connection = injector.getInstance(Connection.class);
            try (connection) {
                IBidPersistenceService persistenceService =
                        injector.getInstance(IBidPersistenceService.class);
                persistenceService.clearBids();
                LotFactory lotFactory = injector.getInstance(LotFactory.class);
                boolean scenariosSucceeded = runScenarios(lotFactory);
                if (!scenariosSucceeded) {
                    removeStaleReport();
                    return 1;
                }
                new HtmlReportGenerator(persistenceService).generate(REPORT_PATH);
                return 0;
            }
        } catch (ProvisionException exception) {
            System.err.println("Не вдалося створити з’єднання з базою даних SQLite");
            removeStaleReport();
            return 1;
        } catch (BidPersistenceException exception) {
            System.err.println("Помилка роботи зі сховищем ставок: " + exception.getMessage());
            removeStaleReport();
            return 1;
        } catch (HtmlReportException exception) {
            System.err.println("Помилка генерації HTML-звіту: " + exception.getMessage());
            removeStaleReport();
            return 1;
        } catch (SQLException exception) {
            System.err.println("Не вдалося закрити з’єднання з базою даних SQLite");
            removeStaleReport();
            return 1;
        }
    }

    private static boolean runScenarios(LotFactory lotFactory) {
        IAcquiringService acquiringService = new AcquiringService("DEMO-MERCHANT");
        Seller seller = new Seller("seller-1", "Олена-продавець", lotFactory);
        Moderator moderator = new Moderator("moderator-1", "Ірина-модератор");
        Bidder firstBidder = new Bidder("bidder-1", "Андрій");
        Bidder secondBidder = new Bidder("bidder-2", "Марія");
        LocalDateTime start = LocalDateTime.of(2026, 11, 13, 10, 0);
        LocalDateTime end = start.plusHours(1);
        boolean succeeded = true;

        System.out.println("=== Основний сценарій ===");
        succeeded &= runIndependentScenario(() ->
                runMainScenario(seller, moderator, firstBidder, secondBidder,
                        acquiringService, start, end));

        System.out.println("=== Однакові суми ставок ===");
        succeeded &= runIndependentScenario(() ->
                runTieScenario(seller, moderator, firstBidder, secondBidder,
                        acquiringService, start, end));

        System.out.println("=== Відхилення та повторне подання ===");
        succeeded &= runIndependentScenario(() ->
                runRejectedScenario(seller, moderator, acquiringService, start, end));
        succeeded &= runIndependentScenario(() ->
                runModerationWithdrawalScenario(seller, acquiringService, start, end));
        succeeded &= runIndependentScenario(() ->
                runRejectedWithdrawalScenario(seller, moderator, acquiringService, start, end));

        System.out.println("=== Альтернативні завершення ===");
        succeeded &= runIndependentScenario(() ->
                runDraftWithdrawalScenario(seller, acquiringService, start, end));
        succeeded &= runIndependentScenario(() ->
                runActiveWithdrawalScenario(seller, moderator, acquiringService, start, end));
        succeeded &= runIndependentScenario(() ->
                runNoWinnerScenario(seller, moderator, acquiringService, start, end));
        return succeeded;
    }

    private static boolean runIndependentScenario(Runnable scenario) {
        try {
            scenario.run();
            return true;
        } catch (BidPersistenceException exception) {
            System.err.println("Помилка збереження ставок: " + exception.getMessage());
            return false;
        }
    }

    private static void runMainScenario(Seller seller, Moderator moderator, Bidder firstBidder,
                                        Bidder secondBidder, IAcquiringService acquiringService,
                                        LocalDateTime start, LocalDateTime end) {
        Lot lot = seller.createLot("lot-1", "Вінтажний годинник", new BigDecimal("100.00"));
        Auction auction = seller.createAuction("auction-1", lot, start, end,
                new BigDecimal("10.00"), acquiringService);
        System.out.printf("Перевірка ролей: продавець=%s, учасник торгів=%s, модератор=%s%n",
                seller.canPerform(lot), firstBidder.canPerform(lot), moderator.canPerform(lot));
        seller.submitForModeration(auction);
        moderator.approve(auction);
        firstBidder.placeBid(auction, new BigDecimal("100.00"), start);
        secondBidder.placeBid(auction, new BigDecimal("110.00"), start.plusMinutes(10));
        secondBidder.placeBid(auction, new BigDecimal("115.00"), end.plusMinutes(1));
        secondBidder.placeBid(auction, new BigDecimal("115.00"), start.plusMinutes(20));
        firstBidder.placeBid(auction, new BigDecimal("120.00"), end);
        auction.close();
        secondBidder.placeBid(auction, new BigDecimal("130.00"), end);
    }

    private static void runTieScenario(Seller seller, Moderator moderator, Bidder firstBidder,
                                       Bidder secondBidder, IAcquiringService acquiringService,
                                       LocalDateTime start, LocalDateTime end) {
        Lot lot = seller.createLot("lot-tie", "Лот для однакових сум ставок", new BigDecimal("1.00"));
        Auction auction = seller.createAuction("auction-tie", lot, start, end,
                new BigDecimal("0.00"), acquiringService);
        seller.submitForModeration(auction);
        moderator.approve(auction);
        firstBidder.placeBid(auction, new BigDecimal("200.00"), start.plusMinutes(5));
        secondBidder.placeBid(auction, new BigDecimal("200.00"), start.plusMinutes(6));
        auction.close();
        System.out.printf("Однакові суми ставок: переможець %s за ранішою ставкою%n",
                auction.getWinner().getDisplayName());
    }

    private static void runRejectedScenario(Seller seller, Moderator moderator,
                                            IAcquiringService acquiringService,
                                            LocalDateTime start, LocalDateTime end) {
        Lot lot = seller.createLot("lot-2", "Навчальний лот", new BigDecimal("50.00"));
        Auction auction = seller.createAuction("auction-2", lot, start, end,
                new BigDecimal("5.00"), acquiringService);
        seller.submitForModeration(auction);
        moderator.reject(auction, "опис потребує уточнення");
        System.out.printf("Повідомлення продавцю: аукціон %s відхилено; причина: %s%n",
                auction.getAuctionId(), auction.getRejectionReason());
        seller.submitForModeration(auction);
    }

    private static void runModerationWithdrawalScenario(Seller seller,
                                                        IAcquiringService acquiringService,
                                                        LocalDateTime start, LocalDateTime end) {
        Lot lot = seller.createLot("lot-2b", "Лот на модерації", new BigDecimal("55.00"));
        Auction auction = seller.createAuction("auction-2b", lot, start, end,
                new BigDecimal("5.00"), acquiringService);
        seller.submitForModeration(auction);
        seller.withdraw(auction);
    }

    private static void runRejectedWithdrawalScenario(Seller seller, Moderator moderator,
                                                      IAcquiringService acquiringService,
                                                      LocalDateTime start, LocalDateTime end) {
        Lot lot = seller.createLot("lot-2c", "Лот після відхилення", new BigDecimal("60.00"));
        Auction auction = seller.createAuction("auction-2c", lot, start, end,
                new BigDecimal("5.00"), acquiringService);
        seller.submitForModeration(auction);
        moderator.reject(auction, "потрібні додаткові характеристики");
        seller.withdraw(auction);
    }

    private static void runDraftWithdrawalScenario(Seller seller,
                                                   IAcquiringService acquiringService,
                                                   LocalDateTime start, LocalDateTime end) {
        Lot lot = seller.createLot("lot-3", "Лот для зняття", new BigDecimal("20.00"));
        Auction auction = seller.createAuction("auction-3", lot, start, end,
                new BigDecimal("2.00"), acquiringService);
        seller.withdraw(auction);
    }

    private static void runActiveWithdrawalScenario(Seller seller, Moderator moderator,
                                                    IAcquiringService acquiringService,
                                                    LocalDateTime start, LocalDateTime end) {
        Lot lot = seller.createLot("lot-4", "Активний лот", new BigDecimal("30.00"));
        Auction auction = seller.createAuction("auction-4", lot, start, end,
                new BigDecimal("3.00"), acquiringService);
        seller.submitForModeration(auction);
        moderator.approve(auction);
        seller.withdraw(auction);
    }

    private static void runNoWinnerScenario(Seller seller, Moderator moderator,
                                            IAcquiringService acquiringService,
                                            LocalDateTime start, LocalDateTime end) {
        Lot lot = seller.createLot("lot-5", "Лот без ставок", new BigDecimal("40.00"));
        Auction auction = seller.createAuction("auction-5", lot, start, end,
                new BigDecimal("4.00"), acquiringService);
        seller.submitForModeration(auction);
        moderator.approve(auction);
        auction.close();
    }

    private static void removeStaleReport() {
        try {
            if (Files.isRegularFile(REPORT_PATH)) {
                Files.deleteIfExists(REPORT_PATH);
            }
        } catch (java.io.IOException exception) {
            System.err.println("Не вдалося видалити застарілий HTML-звіт");
        }
    }
}
