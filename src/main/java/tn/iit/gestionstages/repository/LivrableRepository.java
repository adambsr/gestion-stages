package tn.iit.gestionstages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.gestionstages.model.Livrable;
import java.util.List;

public interface LivrableRepository extends JpaRepository<Livrable, Long> {

    List<Livrable> findByStageIdOrderByDateDepotDescIdDesc(Long stageId);
    boolean existsByEtudiantId(Long etudiantId);
}
