package onlineauction;

import java.util.List;

/** Контракт предметної області для збереження та читання прийнятих ставок. */
public interface IBidPersistenceService {
    /** Видаляє ставки попереднього демонстраційного запуску. */
    void clearBids();

    /** Зберігає прийняту ставку для вказаного лоту. */
    void saveBid(String lotId, Bid bid);

    /** Повертає збережені ставки в порядку запису. */
    List<BidRecord> findAllBids();
}
