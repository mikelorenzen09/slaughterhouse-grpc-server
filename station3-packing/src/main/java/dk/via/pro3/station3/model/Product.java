package dk.via.pro3.station3.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer productId;

    @Enumerated(EnumType.STRING)
    private ProductType productType;

    private String name;
    private LocalDate packagedDate;
    private BigDecimal totalWeightKg;
    private boolean published;

    @OneToMany(mappedBy = "product")
    @OrderBy("partId")
    private List<Part> parts = new ArrayList<>();
}
