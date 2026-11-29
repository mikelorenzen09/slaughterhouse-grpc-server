package dk.via.pro3.station3.messaging;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProductPackedEvent(Integer productId,
                                 String productType,
                                 String name,
                                 LocalDate packagedDate,
                                 List<Integer> trayIds,
                                 List<PartInfo> parts) {

    public record PartInfo(Integer partId, Integer trayId, String animalRegistrationNumber,
                           String partType, BigDecimal weightKg) {
    }
}
