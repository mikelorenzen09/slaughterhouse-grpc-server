package dk.via.pro3.station2.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

// a tray only holds one type of part and has a max weight
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Tray {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer trayId;

    private String partType;
    private BigDecimal maxCapacityKg;
    private BigDecimal currentWeightKg = BigDecimal.ZERO;
    private boolean closed;
    private boolean published;

    @OneToMany(mappedBy = "tray")
    private List<Part> parts = new ArrayList<>();
}
