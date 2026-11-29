package dk.via.pro3.station3.dto;

import java.math.BigDecimal;

public record PartDTO(Integer partId,
                      Integer trayId,
                      String animalRegistrationNumber,
                      String partType,
                      BigDecimal weightKg,
                      Integer productId) {
}
