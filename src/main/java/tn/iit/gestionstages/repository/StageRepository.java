package tn.iit.gestionstages.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import tn.iit.gestionstages.model.Stage;
import java.util.Optional;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import tn.iit.gestionstages.metier.enums.EtatStage;

public interface StageRepository extends JpaRepository<Stage, Long> {

    @Override
    @Query("select s from Stage s join fetch s.etudiant join fetch s.entreprise left join fetch s.enseignant"
            + " order by "
            + "case when s.etat = tn.iit.gestionstages.metier.enums.EtatStage.TERMINE then 1 else 0 end, s.dateDebut desc, s.id desc")
    List<Stage> findAll();

    @Query("select s from Stage s join fetch s.etudiant join fetch s.entreprise left join fetch s.enseignant"
            + " where s.etudiant.id = :etudiantId order by "
            + "case when s.etat = tn.iit.gestionstages.metier.enums.EtatStage.TERMINE then 1 else 0 end, s.dateDebut desc, s.id desc")
    List<Stage> findByEtudiantId(@Param("etudiantId") Long etudiantId);

    @Query("select s from Stage s join fetch s.etudiant join fetch s.entreprise left join fetch s.enseignant"
            + " where s.enseignant.id = :enseignantId order by "
            + "case when s.etat = tn.iit.gestionstages.metier.enums.EtatStage.TERMINE then 1 else 0 end, s.dateDebut desc, s.id desc")
    List<Stage> findByEnseignantId(@Param("enseignantId") Long enseignantId);

    boolean existsByEtudiantId(Long id);
    boolean existsByEntrepriseId(Long id);
    boolean existsByEnseignantId(Long id);
    boolean existsByEtudiantIdAndEtatNot(Long id, EtatStage etat);
    boolean existsByEnseignantIdAndEtatNot(Long id, EtatStage etat);
    long countByEtat(EtatStage etat);
    long countByEnseignantIsNotNull();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Stage s where s.id = :id")
    Optional<Stage> chercherPourMiseAJour(@Param("id") Long id);
}
