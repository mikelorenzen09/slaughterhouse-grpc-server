package dk.via.pro3.station2.dto;

import java.math.BigDecimal;

// for creating a tray only partType and maxCapacityKg are needed
public record TrayDTO(Integer trayId,
                      String partType,
                      BigDecimal maxCapacityKg,
                      BigDecimal currentWeightKg,
                      Boolean closed) {
}
