package dk.via.pro3.station2.repository;

import dk.via.pro3.station2.model.Tray;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TrayRepository extends JpaRepository<Tray, Integer> {

    // locks the tray row so two parts added at the same time cant overfill it
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Tray> findByTrayId(Integer trayId);

    List<Tray> findByClosedTrueAndPublishedFalse();
}
