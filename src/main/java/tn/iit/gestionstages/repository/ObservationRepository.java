package tn.iit.gestionstages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.gestionstages.model.Observation;
import java.util.List;

public interface ObservationRepository extends JpaRepository<Observation, Long> {

    List<Observation> findByStageIdOrderByDateCreationDescIdDesc(Long stageId);
    boolean existsByEnseignantId(Long enseignantId);
}
