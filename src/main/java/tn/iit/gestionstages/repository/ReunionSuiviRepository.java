package tn.iit.gestionstages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.gestionstages.model.ReunionSuivi;
import java.util.Optional;
import java.util.List;

public interface ReunionSuiviRepository extends JpaRepository<ReunionSuivi, Long> {

    List<ReunionSuivi> findByStageIdOrderByDateHeureAscIdAsc(Long stageId);
    Optional<ReunionSuivi> findByIdAndStageId(Long id, Long stageId);
    boolean existsByEnseignantId(Long enseignantId);
}
