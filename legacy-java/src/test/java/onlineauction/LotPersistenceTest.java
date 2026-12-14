package onlineauction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.assistedinject.FactoryModuleBuilder;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class LotPersistenceTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Test
    void persistsOnlyBidsAcceptedByAuction() {
        RecordingService service = new RecordingService();
        Lot lot = createLot(service, "lot-accepted");
        Auction auction = createAuction(lot);
        Bidder bidder = new Bidder("bidder-1", "Андрій");

        auction.submitForModeration();
        auction.approve();
        assertTrue(auction.placeBid(bidder, new BigDecimal("10.00"), START));
        assertFalse(auction.placeBid(bidder, new BigDecimal("11.00"), START.minusMinutes(1)));

        assertEquals(1, service.savedBids.size());
        assertEquals(1, lot.getBids().size());
        assertEquals(1, bidder.getSubmittedBids().size());
    }

    @Test
    void doesNotAddBidToDomainCollectionsWhenPersistenceFails() {
        RecordingService service = new RecordingService();
        service.failNextSave = true;
        Lot lot = createLot(service, "lot-failure");
        Auction auction = createAuction(lot);
        Bidder bidder = new Bidder("bidder-2", "Марія");
        auction.submitForModeration();
        auction.approve();

        assertThrows(BidPersistenceException.class,
                () -> auction.placeBid(bidder, new BigDecimal("10.00"), START));

        assertTrue(lot.getBids().isEmpty());
        assertTrue(bidder.getSubmittedBids().isEmpty());
    }

    private static Lot createLot(RecordingService service, String lotId) {
        Injector injector = Guice.createInjector(new AbstractModule() {
            @Override
            protected void configure() {
                bind(IBidPersistenceService.class).toInstance(service);
                install(new FactoryModuleBuilder().build(LotFactory.class));
            }
        });
        return injector.getInstance(LotFactory.class)
                .createLot(lotId, "Тестовий лот", new BigDecimal("10.00"));
    }

    private static Auction createAuction(Lot lot) {
        return new Auction("auction-" + lot.getLotId(), lot, START, START.plusHours(1),
                BigDecimal.ZERO, (bidder, amount) -> { });
    }

    private static final class RecordingService implements IBidPersistenceService {
        private final List<BidRecord> savedBids = new ArrayList<>();
        private boolean failNextSave;

        @Override
        public void clearBids() {
            savedBids.clear();
        }

        @Override
        public void saveBid(String lotId, Bid bid) {
            if (failNextSave) {
                failNextSave = false;
                throw new BidPersistenceException("Помилка тестового збереження", null);
            }
            savedBids.add(BidRecord.from(lotId, bid));
        }

        @Override
        public List<BidRecord> findAllBids() {
            return List.copyOf(savedBids);
        }

        @Override
        public boolean bidIdExists(String bidId) {
            return savedBids.stream().anyMatch(bid -> bid.bidId().equals(bidId));
        }

        @Override
        public boolean updateBid(String bidId, BigDecimal amount, String bidderId, String bidderName) {
            return false;
        }

        @Override
        public boolean deleteBid(String bidId) {
            return false;
        }
    }
}
