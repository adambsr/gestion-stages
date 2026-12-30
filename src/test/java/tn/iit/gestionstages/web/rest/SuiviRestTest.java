package tn.iit.gestionstages.web.rest;

import tn.iit.gestionstages.support.ConnexionJwtTest;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SuiviRestTest extends SupportRest {
    @Test
    void encadrantGereLesReunionsEtLesRetoursDeSonStage() throws Exception {
        Scenario s = scenario(true);
        var autre = ajouterEtudiant("autre");
        var second = metier.creerStage(stageDonnees(autre.id(), s.entreprise().id()));
        metier.affecterEncadrant(second.id(), s.enseignant().id());
        metier.demarrerStage(second.id());
        var enseignant = ouvrirJwt(s.enseignant().email());
        var etudiant = ouvrirJwt(s.etudiant().email());
        String stage = "/api/stages/" + s.stage().id();
        String reunionsStage = stage + "/reunions";
        String corps = """
                {"dateHeure":"2027-03-12T10:30:00","objet":"Point UML","compteRendu":"Premier entretien"}
                """;

        erreur(envoyer(etudiant, post(reunionsStage), corps), 403, "ACCES_INTERDIT");
        erreur(envoyer(enseignant, post(reunionsStage),
                """
                {"dateHeure":"2028-01-01T10:30:00","objet":"Hors période"}
                """), 400, "VALIDATION").andExpect(jsonPath("$.champs.dateHeure").exists());
        long reunion = lire(envoyer(enseignant, post(reunionsStage), corps)
                .andExpect(status().isCreated())).get("id").asLong();
        String detail = reunionsStage + "/" + reunion;
        erreur(envoyer(enseignant, put("/api/stages/" + second.id() + "/reunions/" + reunion), corps),
                404, "INTROUVABLE");
        envoyer(enseignant, put(detail),
                """
                {"dateHeure":"2027-03-15T14:30:00","objet":"Point modifié"}
                """).andExpect(status().isOk())
                .andExpect(jsonPath("$.dateHeure").value("2027-03-15T14:30:00"))
                .andExpect(jsonPath("$.compteRendu").value(nullValue()))
                .andExpect(jsonPath("$.enseignantId").value(s.enseignant().id().intValue()));
        envoyer(etudiant, get(reunionsStage)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].objet").value("Point modifié"));
        envoyer(enseignant, delete(detail)).andExpect(status().isNoContent()).andExpect(content().string(""));
        erreur(envoyer(enseignant, delete(detail)), 404, "INTROUVABLE");
        envoyer(enseignant, post(stage + "/observations"),
                """
                {"type":"RECOMMANDATION","contenu":"Compléter le diagramme."}
                """).andExpect(status().isCreated());
        envoyer(etudiant, get(stage + "/observations")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].type").value("RECOMMANDATION"))
                .andExpect(jsonPath("$[0].auteur").value("Leila Mansour"));
    }

    @Test
    void reaffectationEtCloturePreserventLesVersions() throws Exception {
        Scenario s = scenario(true);
        var remplacant = ajouterEnseignant("nouvel-encadrant");
        var ancien = ouvrirJwt(s.enseignant().email());
        var etudiant = ouvrirJwt(s.etudiant().email());
        String stage = "/api/stages/" + s.stage().id();
        var etapes = lire(envoyer(etudiant, get(stage + "/etapes")).andExpect(status().isOk()));
        String premiere = stage + "/etapes/" + etapes.get(0).get("id").asLong();
        long ancienne = declarer(etudiant, premiere);
        long nouvelle = declarer(etudiant, premiere);
        String validation = premiere + "/validation";
        erreur(envoyer(etudiant, post(validation), corpsValidation(nouvelle)), 403, "ACCES_INTERDIT");
        long historiqueAvant = historiques.count();
        erreur(envoyer(ancien, post(validation), corpsValidation(ancienne)), 409, "CONFLIT");
        assertThat(historiques.count()).isEqualTo(historiqueAvant);
        assertThat(declarations.count()).isEqualTo(2);
        envoyer(etudiant, get(premiere + "/avancements")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value((int) nouvelle))
                .andExpect(jsonPath("$[1].id").value((int) ancienne));
        envoyer(etudiant, post(stage + "/livrables"),
                """
                {"titre":"Rapport","lien":"https://example.org/rapport.pdf"}
                """).andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value(nullValue()));
        envoyer(etudiant, get(stage + "/livrables")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].titre").value("Rapport"));

        connecter(adminId);
        metier.affecterEncadrant(s.stage().id(), remplacant.id());
        var encadrant = ouvrirJwt(remplacant.email());
        erreur(envoyer(ancien, get(stage)), 403, "ACCES_INTERDIT");
        erreur(envoyer(ancien, post(validation), corpsValidation(nouvelle)), 403, "ACCES_INTERDIT");
        envoyer(encadrant, post(validation), corpsValidation(nouvelle)).andExpect(status().isOk())
                .andExpect(jsonPath("$.declarationValideeId").value((int) nouvelle))
                .andExpect(jsonPath("$.validateurId").value(remplacant.id().intValue()));
        for (int rang = 1; rang < etapes.size(); rang++) {
            String etape = stage + "/etapes/" + etapes.get(rang).get("id").asLong();
            long declaration = declarer(etudiant, etape);
            envoyer(encadrant, post(etape + "/validation"), corpsValidation(declaration))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.etat").value("VALIDEE"));
        }
        envoyer(etudiant, get(stage + "/etat")).andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("TERMINE"));
        envoyer(encadrant, get(stage + "/historique")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].evenement").value("CLOTURE_STAGE"));
        erreur(envoyer(etudiant, post(stage + "/livrables"),
                """
                {"titre":"Dépôt tardif","description":"Clôturé"}
                """), 409, "CONFLIT");
        assertThat(livrables.count()).isEqualTo(1);
        assertThat(declarations.count()).isEqualTo(4);
    }

    private long declarer(ConnexionJwtTest etudiant, String etape) throws Exception {
        return lire(envoyer(etudiant, post(etape + "/avancements"),
                """
                {"description":"Étape préparée"}
                """).andExpect(status().isCreated())).get("id").asLong();
    }

    private String corpsValidation(long declarationId) {
        return "{\"declarationId\":" + declarationId + "}";
    }
}
