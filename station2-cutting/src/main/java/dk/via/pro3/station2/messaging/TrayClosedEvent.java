package dk.via.pro3.station2.messaging;

import java.math.BigDecimal;
import java.util.List;

// the message other stations get when a tray is closed
public record TrayClosedEvent(Integer trayId,
                              String partType,
                              BigDecimal maxCapacityKg,
                              List<PartInfo> parts) {

    public record PartInfo(Integer partId, String animalRegistrationNumber, BigDecimal weightKg) {
    }
}
