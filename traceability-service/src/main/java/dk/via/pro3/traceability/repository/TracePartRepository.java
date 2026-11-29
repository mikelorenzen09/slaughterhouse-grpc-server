package dk.via.pro3.traceability.repository;

import dk.via.pro3.traceability.model.TracePart;
import dk.via.pro3.traceability.model.TraceProduct;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TracePartRepository extends JpaRepository<TracePart, Integer> {
    @Query("select distinct p.animalRegistrationNumber from TracePart p where p.product.productId = :productId order by p.animalRegistrationNumber")
    List<String> findAnimalNumbersByProductId(@Param("productId") int productId);

    @Query("select distinct p.product from TracePart p where p.animalRegistrationNumber = :registrationNumber and p.product is not null order by p.product.productId")
    List<TraceProduct> findProductsByAnimal(@Param("registrationNumber") String registrationNumber);
}