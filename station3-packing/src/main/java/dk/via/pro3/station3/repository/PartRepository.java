package dk.via.pro3.station3.repository;

import dk.via.pro3.station3.model.Part;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface PartRepository extends JpaRepository<Part, Integer> {

    List<Part> findByPartIdInOrderByPartId(Collection<Integer> partIds);

    List<Part> findByProductIsNullOrderByPartId();

    List<Part> findByProductIsNullAndPartTypeOrderByPartId(String partType);
}
