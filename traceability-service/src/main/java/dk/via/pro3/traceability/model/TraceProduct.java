package dk.via.pro3.traceability.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity @Table(name = "product") @Getter @Setter @NoArgsConstructor
public class TraceProduct {
    @Id private Integer productId;
    private String productType;
    private String name;
    private LocalDate packagedDate;
}