package dk.via.pro3.traceability.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity @Table(name = "tray") @Getter @Setter @NoArgsConstructor
public class TraceTray {
    @Id private Integer trayId;
    private String partType;
    private BigDecimal maxCapacityKg;
}