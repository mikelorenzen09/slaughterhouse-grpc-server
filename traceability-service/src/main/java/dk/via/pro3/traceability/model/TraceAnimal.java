package dk.via.pro3.traceability.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity @Table(name = "animal") @Getter @Setter @NoArgsConstructor
public class TraceAnimal {
    @Id private String registrationNumber;
    private String species;
    private BigDecimal weightKg;
    private LocalDate arrivalDate;
    private String origin;
}