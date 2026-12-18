package tn.iit.gestionstages.metier.impl;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.transaction.TestTransaction;
import tn.iit.gestionstages.metier.dto.*;
import tn.iit.gestionstages.metier.enums.*;
import tn.iit.gestionstages.model.*;

import static org.assertj.core.api.Assertions.assertThat;
import static tn.iit.gestionstages.support.DonneesPersistance.*;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:mapping;DB_CLOSE_DELAY=-1",
        showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(MetierMapper.class)
class MetierMapperTest {

    @Autowired TestEntityManager em;
    @Autowired MetierMapper mapper;

    @Test
    void vuesCompletesRestentUtilisablesApresLaTransaction() {
        compte(em, Role.ADMIN, "admin-mapping@example.test");
        Stage s = stage(em, "mapping");
        s.getEntreprise().setAdresse("Sfax");
        s.getEntreprise().setEmail("contact@example.test");
        s.getEntreprise().setTelephone("+21612345678");
        EtapeProgression e = etape(em, s, 1);
        DeclarationAvancement d = declaration(em, e, "Travail terminé");
        e.setEtat(EtatEtape.VALIDEE);
        e.setDeclarationValidee(d);
        e.setValidateur(s.getEnseignant());
        e.setDateValidation(DATE);
        ReunionSuivi r = reunion(em, s, "Réunion");
        r.setCompteRendu("Discussion");
        Observation o = observation(em, s, "Recommandation");
        Livrable l = livrable(em, s, "Rapport");
        l.setLien("https://example.org/rapport");
        HistoriqueStage h = historique(em, s);
        em.flush();
        em.clear();

        Stage relu = em.find(Stage.class, s.getId());
        CompteVue compte = mapper.versVue(relu.getEtudiant().getCompte());
        EtudiantVue etudiant = mapper.versVue(relu.getEtudiant());
        EnseignantVue enseignant = mapper.versVue(relu.getEnseignant());
        EntrepriseVue entreprise = mapper.versVue(relu.getEntreprise());
        StageVue stage = mapper.versVue(relu, 1, 3);
        EtapeVue etape = mapper.versVue(em.find(EtapeProgression.class, e.getId()), d.getId());
        DeclarationVue declaration = mapper.versVue(em.find(DeclarationAvancement.class, d.getId()));
        ReunionVue reunion = mapper.versVue(em.find(ReunionSuivi.class, r.getId()));
        ObservationVue observation = mapper.versVue(em.find(Observation.class, o.getId()));
        LivrableVue livrable = mapper.versVue(em.find(Livrable.class, l.getId()));
        HistoriqueVue historique = mapper.versVue(em.find(HistoriqueStage.class, h.getId()), "Leila Mansour");
        TestTransaction.end();

        assertThat(compte).isEqualTo(new CompteVue(s.getEtudiant().getCompte().getId(),
                "etudiantmapping@example.test", Role.ETUDIANT, true));
        assertThat(compte.id()).isNotEqualTo(etudiant.id());
        assertThat(etudiant).isEqualTo(new EtudiantVue(s.getEtudiant().getId(), compte.id(),
                "IIT-mapping", "Ben Ali", "Amine", "etudiantmapping@example.test", "GL3", true));
        assertThat(enseignant).isEqualTo(new EnseignantVue(s.getEnseignant().getId(),
                s.getEnseignant().getCompte().getId(), "Mansour", "Leila",
                "enseignantmapping@example.test", "Informatique", true));
        assertThat(entreprise).isEqualTo(new EntrepriseVue(s.getEntreprise().getId(),
                "Entreprise mapping", "Sfax", "contact@example.test", "+21612345678"));
        assertThat(stage).isEqualTo(new StageVue(s.getId(), etudiant.id(), "IIT-mapping", "Ben Ali",
                "Amine", entreprise.id(), "Entreprise mapping", enseignant.id(), "Mansour", "Leila",
                "Conception et réalisation", s.getDateDebut(), s.getDateFin(), EtatStage.PLANIFIE, 1, 3));
        assertThat(etape).isEqualTo(new EtapeVue(e.getId(), s.getId(), 1, "Etape 1", EtatEtape.VALIDEE,
                d.getId(), d.getId(), enseignant.id(), DATE));
        assertThat(declaration).isEqualTo(new DeclarationVue(d.getId(), s.getId(), e.getId(),
                etudiant.id(), "Travail terminé", DATE));
        assertThat(reunion).isEqualTo(new ReunionVue(r.getId(), s.getId(), enseignant.id(),
                "Leila Mansour", r.getDateHeure(), "Réunion", "Discussion"));
        assertThat(observation).isEqualTo(new ObservationVue(o.getId(), s.getId(), enseignant.id(),
                "Leila Mansour", TypeObservation.RECOMMANDATION, "Recommandation", DATE));
        assertThat(livrable).isEqualTo(new LivrableVue(l.getId(), s.getId(), etudiant.id(), "Rapport",
                "Description du livrable", "https://example.org/rapport", DATE));
        assertThat(historique).isEqualTo(new HistoriqueVue(h.getId(), s.getId(),
                EvenementStage.AFFECTATION, "Leila Mansour", Role.ENSEIGNANT, DATE,
                "Affectation de l'encadrant", null, null));
        assertThat(compte.toString()).doesNotContain("motDePasse", "hash-fictif");
    }

    @Test
    void champsFacultatifsRestentNulsAvantAffectationEtSoumission() {
        Stage s = stage(em, "nullable");
        s.setEnseignant(null);
        s.getEtudiant().getCompte().setActif(false);
        EtapeProgression e = etape(em, s, 1);
        em.flush();
        em.clear();

        StageVue vue = mapper.versVue(em.find(Stage.class, s.getId()), 0, 3);
        EtapeVue etape = mapper.versVue(em.find(EtapeProgression.class, e.getId()), null);
        assertThat(vue.enseignantId()).isNull();
        assertThat(vue.nomEnseignant()).isNull();
        assertThat(vue.prenomEnseignant()).isNull();
        assertThat(etape.derniereDeclarationId()).isNull();
        assertThat(etape.declarationValideeId()).isNull();
        assertThat(etape.validateurId()).isNull();
        assertThat(etape.dateValidation()).isNull();
        assertThat(mapper.versVue(em.find(Etudiant.class, s.getEtudiant().getId())).actif()).isFalse();
        EntrepriseVue entreprise = mapper.versVue(em.find(Entreprise.class, s.getEntreprise().getId()));
        assertThat(entreprise.adresse()).isNull();
        assertThat(entreprise.email()).isNull();
        assertThat(entreprise.telephone()).isNull();
    }

    @Test
    void auteurOriginalEstMappeApresReaffectation() {
        Stage s = stage(em, "auteur");
        ReunionSuivi r = reunion(em, s, "Réunion initiale");
        Observation o = observation(em, s, "Retour initial");
        Long ancien = s.getEnseignant().getId();
        Enseignant nouveau = enseignant(em, "remplacant");
        nouveau.setPrenom("Autre");
        s.setEnseignant(nouveau);
        em.flush();
        em.clear();

        assertThat(mapper.versVue(em.find(ReunionSuivi.class, r.getId())).enseignantId()).isEqualTo(ancien);
        assertThat(mapper.versVue(em.find(Observation.class, o.getId())).auteur()).isEqualTo("Leila Mansour");
    }

    @Test
    void livrableAccepteLesDeuxRepresentationsDuContrat() {
        Stage s = stage(em, "livrables");
        Livrable description = livrable(em, s, "Informations seules");
        Livrable lien = livrable(em, s, "Lien seul");
        lien.setDescription(null);
        lien.setLien("https://example.org/livrable");
        em.flush();
        em.clear();
        assertThat(mapper.versVue(em.find(Livrable.class, description.getId())).lien()).isNull();
        assertThat(mapper.versVue(em.find(Livrable.class, lien.getId())).description()).isNull();
    }
}
