package dk.via.pro3.traceability.repository;

import dk.via.pro3.traceability.model.TraceProduct;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TraceProductRepository extends JpaRepository<TraceProduct, Integer> {}