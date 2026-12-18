package tn.iit.gestionstages.support;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import tn.iit.gestionstages.model.*;
import tn.iit.gestionstages.metier.enums.*;

/** Donnees fictives pour tester le stockage, sans service metier. */
public final class DonneesPersistance {

    public static final Instant DATE = Instant.parse("2027-03-15T14:00:00.123456Z");

    private DonneesPersistance() {
    }

    public static Compte compte(TestEntityManager em, Role role, String email) {
        Compte c = new Compte();
        c.setEmail(email);
        c.setMotDePasseHash("hash-fictif-reserve-aux-tests-de-persistance");
        c.setRole(role);
        c.setActif(true);
        return em.persist(c);
    }

    public static Etudiant etudiant(TestEntityManager em, String suffixe) {
        Etudiant e = new Etudiant();
        e.setCompte(compte(em, Role.ETUDIANT, "etudiant" + suffixe + "@example.test"));
        e.setMatricule("IIT-" + suffixe);
        e.setNom("Ben Ali");
        e.setPrenom("Amine");
        e.setClasse("GL3");
        return em.persist(e);
    }

    public static Enseignant enseignant(TestEntityManager em, String suffixe) {
        Enseignant e = new Enseignant();
        e.setCompte(compte(em, Role.ENSEIGNANT, "enseignant" + suffixe + "@example.test"));
        e.setNom("Mansour");
        e.setPrenom("Leila");
        e.setSpecialite("Informatique");
        return em.persist(e);
    }

    public static Entreprise entreprise(TestEntityManager em, String nom) {
        Entreprise e = new Entreprise();
        e.setRaisonSociale(nom);
        return em.persist(e);
    }

    public static Stage stage(TestEntityManager em, String suffixe) {
        Stage s = new Stage();
        s.setEtudiant(etudiant(em, suffixe));
        s.setEntreprise(entreprise(em, "Entreprise " + suffixe));
        s.setEnseignant(enseignant(em, suffixe));
        s.setSujet("Conception et réalisation");
        s.setDateDebut(LocalDate.of(2027, 2, 1));
        s.setDateFin(LocalDate.of(2027, 5, 31));
        s.setEtat(EtatStage.PLANIFIE);
        return em.persist(s);
    }

    public static EtapeProgression etape(TestEntityManager em, Stage stage, int ordre) {
        EtapeProgression e = new EtapeProgression();
        e.setOrdre(ordre);
        e.setLibelle("Etape " + ordre);
        e.setEtat(EtatEtape.A_FAIRE);
        stage.ajouterEtape(e);
        return em.persist(e);
    }

    public static DeclarationAvancement declaration(TestEntityManager em, EtapeProgression etape,
                                                    String texte) {
        DeclarationAvancement d = new DeclarationAvancement();
        d.setDescription(texte);
        d.setDateDeclaration(DATE);
        d.setEtudiant(etape.getStage().getEtudiant());
        etape.ajouterDeclaration(d);
        return em.persist(d);
    }

    public static ReunionSuivi reunion(TestEntityManager em, Stage stage, String objet) {
        ReunionSuivi r = new ReunionSuivi();
        r.setStage(stage);
        r.setEnseignant(stage.getEnseignant());
        r.setDateHeure(LocalDateTime.of(2027, 3, 12, 10, 30));
        r.setObjet(objet);
        return em.persist(r);
    }

    public static Observation observation(TestEntityManager em, Stage stage, String contenu) {
        Observation o = new Observation();
        o.setStage(stage);
        o.setEnseignant(stage.getEnseignant());
        o.setType(TypeObservation.RECOMMANDATION);
        o.setContenu(contenu);
        o.setDateCreation(DATE);
        return em.persist(o);
    }

    public static Livrable livrable(TestEntityManager em, Stage stage, String titre) {
        Livrable l = new Livrable();
        l.setStage(stage);
        l.setEtudiant(stage.getEtudiant());
        l.setTitre(titre);
        l.setDescription("Description du livrable");
        l.setDateDepot(DATE);
        return em.persist(l);
    }

    public static HistoriqueStage historique(TestEntityManager em, Stage stage) {
        HistoriqueStage h = new HistoriqueStage();
        h.setStage(stage);
        h.setAuteur(stage.getEnseignant().getCompte());
        h.setEncadrantAffecte(stage.getEnseignant());
        h.setEvenement(EvenementStage.AFFECTATION);
        h.setDateEvenement(DATE);
        h.setDetail("Affectation de l'encadrant");
        return em.persist(h);
    }
}
