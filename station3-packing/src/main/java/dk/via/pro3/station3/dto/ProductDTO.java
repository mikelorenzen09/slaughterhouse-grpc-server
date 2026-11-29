package dk.via.pro3.station3.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProductDTO(Integer productId,
                         String productType,
                         String name,
                         LocalDate packagedDate,
                         BigDecimal totalWeightKg,
                         List<Integer> trayIds,
                         List<String> animalRegistrationNumbers,
                         List<PartDTO> parts) {
}
