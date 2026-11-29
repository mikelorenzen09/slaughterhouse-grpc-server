package dk.via.pro3.station2.dto;

import java.math.BigDecimal;

public record PartDTO(Integer partId,
                      String animalRegistrationNumber,
                      String partType,
                      BigDecimal weightKg,
                      Integer trayId) {
}
