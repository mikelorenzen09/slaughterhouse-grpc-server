package dk.via.pro3.traceability.repository;

import dk.via.pro3.traceability.model.TraceAnimal;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TraceAnimalRepository extends JpaRepository<TraceAnimal, String> {}