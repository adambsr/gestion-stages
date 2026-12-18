package tn.iit.gestionstages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.gestionstages.model.EtapeProgression;
import java.util.Optional;
import java.util.List;
import tn.iit.gestionstages.metier.enums.EtatEtape;

public interface EtapeProgressionRepository extends JpaRepository<EtapeProgression, Long> {

    List<EtapeProgression> findByStageIdOrderByOrdreAsc(Long stageId);
    Optional<EtapeProgression> findByIdAndStageId(Long id, Long stageId);
    long countByStageId(Long stageId);
    long countByStageIdAndEtat(Long stageId, EtatEtape etat);
    boolean existsByValidateurId(Long enseignantId);
}
