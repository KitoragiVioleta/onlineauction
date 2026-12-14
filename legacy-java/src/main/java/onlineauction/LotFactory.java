package onlineauction;

import com.google.inject.assistedinject.Assisted;
import java.math.BigDecimal;

/** Фабрика Guice для лотів із параметрами, відомими лише під час сценарію. */
public interface LotFactory {
    Lot createLot(@Assisted("lotId") String lotId, @Assisted("description") String description,
                  @Assisted BigDecimal startingPrice);
}
