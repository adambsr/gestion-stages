package tn.iit.gestionstages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.gestionstages.model.Enseignant;
import java.util.Optional;
import java.util.List;

public interface EnseignantRepository extends JpaRepository<Enseignant, Long> {

    Optional<Enseignant> findByCompteId(Long compteId);
    List<Enseignant> findAllByOrderByNomAscPrenomAscIdAsc();
}
