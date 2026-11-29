package dk.via.pro3.traceability.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity @Table(name = "part") @Getter @Setter @NoArgsConstructor
public class TracePart {
    @Id private Integer partId;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "tray_id") private TraceTray tray;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "product_id") private TraceProduct product;
    private String animalRegistrationNumber;
    private String partType;
    private BigDecimal weightKg;
}