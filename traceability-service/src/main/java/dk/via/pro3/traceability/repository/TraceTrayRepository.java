package dk.via.pro3.traceability.repository;

import dk.via.pro3.traceability.model.TraceTray;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TraceTrayRepository extends JpaRepository<TraceTray, Integer> {}