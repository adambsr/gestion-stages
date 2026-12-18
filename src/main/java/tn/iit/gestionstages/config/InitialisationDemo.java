package tn.iit.gestionstages.config;

import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import tn.iit.gestionstages.metier.StageMetierI;
import tn.iit.gestionstages.metier.dto.*;
import tn.iit.gestionstages.metier.enums.Role;
import tn.iit.gestionstages.metier.enums.TypeObservation;
import tn.iit.gestionstages.repository.CompteRepository;
import tn.iit.gestionstages.security.ComptePrincipal;

/** Donnees fictives, uniquement sur demande dans la base locale de demonstration. */
@Component
@Profile("local & demo & !test & !mariadb-test")
@Order(1)
public class InitialisationDemo implements ApplicationRunner {

    private final StageMetierI metier;
    private final CompteRepository comptes;
    private final JdbcTemplate jdbc;
    private final Environment environment;

    public InitialisationDemo(StageMetierI metier, CompteRepository comptes, JdbcTemplate jdbc, Environment environment) {
        this.metier = metier;
        this.comptes = comptes;
        this.jdbc = jdbc;
        this.environment = environment;
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void run(ApplicationArguments args) {
        if (!"gestion_stages_demo".equals(jdbc.queryForObject("SELECT DATABASE()", String.class))) {
            throw new IllegalStateException("Le profil demo exige la base gestion_stages_demo.");
        }
        var administrateurs = comptes.findAll();
        if (administrateurs.size() != 1 || administrateurs.get(0).getRole() != Role.ADMIN) {
            return;
        }
        try {
            connecter(administrateurs.get(0).getId());
            if (!metier.listerEtudiants().isEmpty() || !metier.listerEnseignants().isEmpty()
                    || !metier.listerEntreprises().isEmpty() || !metier.listerStages().isEmpty()) {
                return;
            }
            String motDePasse = environment.getProperty("DEMO_PASSWORD");
            if (motDePasse == null || motDePasse.isBlank()) {
                throw new IllegalStateException("DEMO_PASSWORD est nécessaire pour initialiser les comptes fictifs.");
            }
            Long adminId = administrateurs.get(0).getId();
            EtudiantVue etudiant = metier.ajouterEtudiant(new EtudiantDonnees("DEMO-001", "Ben Ali", "Amine",
                    "etudiant.demo@example.test", "GL3"), motDePasse);
            EtudiantVue autre = metier.ajouterEtudiant(new EtudiantDonnees("DEMO-002", "Trabelsi", "Sara",
                    "etudiante.demo@example.test", "GL3"), motDePasse);
            EnseignantVue enseignant = metier.ajouterEnseignant(new EnseignantDonnees("Mansour", "Leila",
                    "enseignant.demo@example.test", "Informatique"), motDePasse);
            EnseignantVue autreEnseignant = metier.ajouterEnseignant(new EnseignantDonnees("Gharbi", "Sami",
                    "enseignant2.demo@example.test", "Systèmes"), motDePasse);
            EntrepriseVue societe = metier.ajouterEntreprise(new EntrepriseDonnees("Entreprise Démo", "Sfax",
                    "contact.demo@example.test", null));

            LocalDate debut = LocalDate.of(2027, 2, 1);
            StageVue ancien = creerEtDemarrer(etudiant, enseignant, societe, "Projet historique",
                    debut.minusYears(1), debut.minusYears(1).plusMonths(4));
            connecter(etudiant.compteId());
            var etapes = metier.listerEtapes(ancien.id());
            for (EtapeVue etape : etapes) {
                connecter(etudiant.compteId());
                DeclarationVue declaration = metier.declarerAvancement(ancien.id(), etape.id(),
                        new AvancementDonnees("Travail terminé pour " + etape.libelle()));
                connecter(enseignant.compteId());
                metier.validerEtape(ancien.id(), etape.id(), declaration.id());
            }

            connecter(adminId);
            StageVue courant = creerEtDemarrer(etudiant, enseignant, societe, "Application de suivi",
                    debut, debut.plusMonths(4));
            creerEtDemarrer(autre, autreEnseignant, societe, "Gestion documentaire",
                    debut, debut.plusMonths(4));
            connecter(etudiant.compteId());
            Long premiere = metier.listerEtapes(courant.id()).get(0).id();
            metier.declarerAvancement(courant.id(), premiere, new AvancementDonnees("Première analyse"));
            metier.declarerAvancement(courant.id(), premiere, new AvancementDonnees("Analyse révisée"));
            metier.deposerLivrable(courant.id(), new LivrableDonnees("Analyse", "Document fictif", null));
            connecter(enseignant.compteId());
            metier.ajouterReunion(courant.id(), new ReunionDonnees(debut.plusDays(7).atTime(10, 0),
                    "Cadrage", "Réunion de démonstration"));
            metier.ajouterObservation(courant.id(), new ObservationDonnees(TypeObservation.RECOMMANDATION,
                    "Préciser les objectifs du stage."));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private StageVue creerEtDemarrer(EtudiantVue etudiant, EnseignantVue enseignant, EntrepriseVue entreprise,
            String sujet, LocalDate debut, LocalDate fin) {
        StageVue stage = metier.creerStage(new StageDonnees(etudiant.id(), entreprise.id(), sujet, debut, fin));
        metier.affecterEncadrant(stage.id(), enseignant.id());
        return metier.demarrerStage(stage.id());
    }

    private void connecter(Long compteId) {
        ComptePrincipal principal = new ComptePrincipal(comptes.findById(compteId).orElseThrow());
        principal.eraseCredentials();
        var contexte = SecurityContextHolder.createEmptyContext();
        contexte.setAuthentication(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        SecurityContextHolder.setContext(contexte);
    }
}
