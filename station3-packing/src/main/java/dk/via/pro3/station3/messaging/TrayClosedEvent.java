package dk.via.pro3.station3.messaging;

import java.math.BigDecimal;
import java.util.List;

public record TrayClosedEvent(Integer trayId,
                              String partType,
                              BigDecimal maxCapacityKg,
                              List<PartInfo> parts) {

    public record PartInfo(Integer partId, String animalRegistrationNumber, BigDecimal weightKg) {
    }
}
