package tn.iit.gestionstages.web.rest;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ContratRestTest extends SupportRest {
    @Test
    void lecturesRespectentLePerimetreEtLesSchemas() throws Exception {
        Scenario s = scenario(false);
        var autre = ajouterEtudiant("autre");
        var planification = metier.creerStage(stageDonnees(autre.id(), s.entreprise().id()));
        var enseignant = ouvrirSession(s.enseignant().email());
        var etudiant = ouvrirSession(autre.email());
        String stage = "/api/stages/" + s.stage().id();
        String stageAutre = "/api/stages/" + planification.id();

        envoyer(enseignant, get("/api/stages")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(s.stage().id().intValue()));
        envoyer(etudiant, get("/api/stages")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(planification.id().intValue()));
        envoyer(etudiant, get(stageAutre)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(16))
                .andExpect(jsonPath("$.enseignantId").value(nullValue()))
                .andExpect(jsonPath("$.dateDebut").value("2027-02-01"));
        envoyer(enseignant, get(stage + "/etat")).andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("PLANIFIE"));
        envoyer(enseignant, get(stage + "/historique")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].evenement").value("AFFECTATION"));
        for (String suffixe : List.of("/reunions", "/observations", "/livrables")) {
            envoyer(enseignant, get(stage + suffixe)).andExpect(status().isOk())
                    .andExpect(content().json("[]"));
        }
        envoyer(enseignant, get(stage + "/etapes")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].declarationValideeId").value(nullValue()));
        erreur(envoyer(enseignant, get(stageAutre)), 403, "ACCES_INTERDIT");
        erreur(envoyer(etudiant, get(stage)), 403, "ACCES_INTERDIT");
        erreur(envoyer(etudiant, get(stageAutre + "/etapes/999999/avancements")), 404, "INTROUVABLE");
    }

    @Test
    void filtresEtRoutageRetournentLesCodesDuContrat() throws Exception {
        Scenario s = scenario(true);
        String chemin = "/api/stages/" + s.stage().id() + "/reunions";
        SecurityContextHolder.clearContext();
        erreur(mvc.perform(post(chemin).servletPath(chemin)), 401, "NON_AUTHENTIFIE");
        var enseignant = ouvrirSession(s.enseignant().email());
        var admin = ouvrirSession("admin@example.test");
        erreur(mvc.perform(post(chemin).servletPath(chemin).session(enseignant.session())), 403, "CSRF_INVALIDE");
        erreur(mvc.perform(post(chemin).servletPath(chemin).session(enseignant.session())
                .header(enseignant.entete(), "jeton-invalide")), 403, "CSRF_INVALIDE");
        erreur(envoyer(admin, get(chemin).servletPath(chemin)), 403, "ACCES_INTERDIT");
        erreur(envoyer(enseignant, patch(chemin)), 405, "METHODE_INTERDITE")
                .andExpect(header().string(HttpHeaders.ALLOW, containsString("POST")));
        erreur(envoyer(enseignant, post(chemin).contentType(MediaType.TEXT_PLAIN).content("exemple")),
                415, "FORMAT_INVALIDE");
        erreur(envoyer(enseignant, post(chemin)), 400, "VALIDATION");
        erreur(envoyer(enseignant, post(chemin), "null"), 400, "VALIDATION");
        erreur(envoyer(enseignant, get("/api/stages/1/route-inconnue")), 404, "INTROUVABLE");
        assertThat(reunions.count()).isZero();
    }

    @Test
    void validationRefuseLesChampsTypesEtFormatsInvalidesSansEcrire() throws Exception {
        Scenario s = scenario(true);
        var enseignant = ouvrirSession(s.enseignant().email());
        var etudiant = ouvrirSession(s.etudiant().email());
        String stage = "/api/stages/" + s.stage().id();
        long etape = lire(envoyer(etudiant, get(stage + "/etapes"))).get(0).get("id").asLong();

        erreur(envoyer(enseignant, get("/api/stages/0")), 400, "VALIDATION")
                .andExpect(jsonPath("$.champs.stageId").exists());
        erreur(envoyer(enseignant, get("/api/stages/invalide")), 400, "VALIDATION");
        erreur(envoyer(enseignant, post(stage + "/reunions"), "{}"), 400, "VALIDATION")
                .andExpect(jsonPath("$.champs.objet").exists());
        erreur(envoyer(enseignant, post(stage + "/reunions"),
                """
                {"dateHeure":"2027-03-12T10:30:00Z","objet":"Réunion"}
                """), 400, "VALIDATION").andExpect(jsonPath("$.champs.dateHeure").exists());
        erreur(envoyer(enseignant, post(stage + "/observations"),
                """
                {"type":"OBSERVATION","contenu":"Retour","auteur":"autre"}
                """), 400, "VALIDATION").andExpect(jsonPath("$.champs.auteur").exists());
        for (String type : List.of("0", "\"0\"", "\"INCONNU\"")) {
            erreur(envoyer(enseignant, post(stage + "/observations"),
                    "{\"type\":" + type + ",\"contenu\":\"Retour\"}"), 400, "VALIDATION");
        }
        for (String id : List.of("\"1\"", "1.3", "0")) {
            erreur(envoyer(enseignant, post(stage + "/etapes/" + etape + "/validation"),
                    "{\"declarationId\":" + id + "}"), 400, "VALIDATION");
        }
        erreur(envoyer(etudiant, post(stage + "/livrables"), "{\"titre\":42}"), 400, "VALIDATION");
        erreur(envoyer(etudiant, post(stage + "/livrables"), "{\"titre\":\"Rapport\"}"), 400, "VALIDATION")
                .andExpect(jsonPath("$.champs.description").exists());
        erreur(envoyer(etudiant, post(stage + "/livrables"), "{"), 400, "VALIDATION");
        assertThat(reunions.count() + observations.count() + livrables.count()).isZero();
    }
}
