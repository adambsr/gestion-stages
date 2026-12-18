package tn.iit.gestionstages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.gestionstages.model.Entreprise;
import java.util.List;

public interface EntrepriseRepository extends JpaRepository<Entreprise, Long> {

    List<Entreprise> findAllByOrderByRaisonSocialeAscIdAsc();
    List<Entreprise> findByRaisonSocialeContainingIgnoreCase(String texte);
}
