package dk.via.pro3.station3.repository;

import dk.via.pro3.station3.model.Tray;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TrayRepository extends JpaRepository<Tray, Integer> {
}
