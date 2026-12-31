package tn.iit.gestionstages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.gestionstages.model.DeclarationAvancement;
import java.util.Optional;
import java.util.List;

public interface DeclarationAvancementRepository extends JpaRepository<DeclarationAvancement, Long> {

    List<DeclarationAvancement> findByEtapeIdOrderByIdDesc(Long etapeId);
    Optional<DeclarationAvancement> findFirstByEtapeIdOrderByIdDesc(Long etapeId);
    Optional<DeclarationAvancement> findByIdAndEtapeId(Long id, Long etapeId);
    boolean existsByEtudiantId(Long etudiantId);
}
