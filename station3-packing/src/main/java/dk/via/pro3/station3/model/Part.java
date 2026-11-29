package dk.via.pro3.station3.model;

import jakarta.persistence.Entity;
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
    private Integer partId;

    @ManyToOne
    @JoinColumn(name = "tray_id")
    private Tray tray;

    private String animalRegistrationNumber;
    private String partType;
    private BigDecimal weightKg;

    @ManyToOne
    @JoinColumn(name = "product_id")
    private Product product;
}
