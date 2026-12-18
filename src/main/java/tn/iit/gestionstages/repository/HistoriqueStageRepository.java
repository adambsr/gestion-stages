package tn.iit.gestionstages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.gestionstages.model.HistoriqueStage;
import java.util.List;

public interface HistoriqueStageRepository extends JpaRepository<HistoriqueStage, Long> {

    List<HistoriqueStage> findByStageIdOrderByDateEvenementDescIdDesc(Long stageId);
    boolean existsByAuteurId(Long compteId);
    boolean existsByEncadrantAffecteId(Long enseignantId);
}
