package onlineauction;

import java.util.List;

/** Контракт предметної області для збереження та читання прийнятих ставок. */
public interface IBidPersistenceService {
    /** Видаляє всі ставки; використовується лише тестами та явними операціями сховища. */
    void clearBids();

    /** Зберігає прийняту ставку для вказаного лоту. */
    void saveBid(String lotId, Bid bid);

    /** Повертає збережені ставки в порядку запису. */
    List<BidRecord> findAllBids();

    /** Перевіряє наявність глобально унікального ідентифікатора ставки. */
    boolean bidIdExists(String bidId);

    /** Оновлює дозволені поля ставки й повертає false, якщо її не знайдено. */
    boolean updateBid(String bidId, java.math.BigDecimal amount, String bidderId, String bidderName);

    /** Видаляє ставку й повертає false, якщо її не знайдено. */
    boolean deleteBid(String bidId);
}
