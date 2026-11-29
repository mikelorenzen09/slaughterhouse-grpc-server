package dk.via.pro3.station2.repository;

import dk.via.pro3.station2.model.Part;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PartRepository extends JpaRepository<Part, Integer> {
    List<Part> findByTray_TrayId(Integer trayId);

    List<Part> findByAnimalRegistrationNumber(String animalRegistrationNumber);
}
