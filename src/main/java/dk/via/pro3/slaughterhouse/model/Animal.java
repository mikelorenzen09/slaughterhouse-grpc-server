package dk.via.pro3.slaughterhouse.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity @Getter @Setter @NoArgsConstructor
public class Animal {
    @Id private String registrationNumber;
    private String species;
    private BigDecimal weightKg;
    private LocalDate arrivalDate;
    private String origin;
    private boolean published;
}