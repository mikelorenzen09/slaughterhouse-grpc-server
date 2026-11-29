package dk.via.pro3.station2.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Part {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer partId;

    // just the reg number, the animal itself is saved in station 1
    private String animalRegistrationNumber;
    private String partType;
    private BigDecimal weightKg;

    @ManyToOne
    @JoinColumn(name = "tray_id")
    private Tray tray;
}
