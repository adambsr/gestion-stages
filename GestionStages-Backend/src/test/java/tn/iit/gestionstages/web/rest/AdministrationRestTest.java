package tn.iit.gestionstages.web.rest;

import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdministrationRestTest extends SupportRest {
    @Test
    void lesReferentielsAcceptentLesActionsAutoriseesEtSignalentLesChampsInvalides() throws Exception {
        var admin = ouvrirJwt("admin@example.test");
        String entreprises = "/api/admin/entreprises";
        envoyer(admin, get(entreprises)).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        erreur(envoyer(admin, post(entreprises), "{\"raisonSociale\":\"\"}"), 400, "VALIDATION")
                .andExpect(jsonPath("$.champs.raisonSociale").isNotEmpty());

        var entreprise = lire(envoyer(admin, post(entreprises), "{\"raisonSociale\":\"Atelier\"}")
                .andExpect(status().isCreated()));
        String fiche = entreprises + "/" + entreprise.get("id").asLong();
        envoyer(admin, put(fiche), "{\"raisonSociale\":\"Atelier modifié\",\"telephone\":\"12345678\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.raisonSociale").value("Atelier modifié"));
        envoyer(admin, get(fiche)).andExpect(jsonPath("$.telephone").value("12345678"));
        envoyer(admin, delete(fiche)).andExpect(status().isNoContent());
        erreur(envoyer(admin, get(fiche)), 404, "INTROUVABLE");

        var etudiant = lire(envoyer(admin, post("/api/admin/etudiants"), """
                {"matricule":"CSR-02","nom":"Test","prenom":"Étudiant","email":"activation@example.test",
                 "classe":"GL3","motDePasseInitial":"%s"}
                """.formatted(MOT_DE_PASSE)).andExpect(status().isCreated()));
        String profil = "/api/admin/etudiants/" + etudiant.get("id").asLong();
        String compte = "/api/admin/comptes/" + etudiant.get("compteId").asLong() + "/activation";
        var etudiantJwt = ouvrirJwt("activation@example.test");
        envoyer(admin, put(compte), "{\"actif\":false}").andExpect(status().isNoContent());
        envoyer(admin, get(profil)).andExpect(jsonPath("$.actif").value(false));
        erreur(envoyer(etudiantJwt, get("/api/stages").servletPath("/api/stages")), 401, "NON_AUTHENTIFIE");
        envoyer(admin, put(compte), "{\"actif\":true}").andExpect(status().isNoContent());
        envoyer(admin, get(profil)).andExpect(jsonPath("$.actif").value(true));
        envoyer(admin, delete(profil)).andExpect(status().isNoContent());
    }

    @Test
    void administrationCsrPartageLeStageAvecLesParcoursExistants() throws Exception {
        var admin = ouvrirJwt("admin@example.test");
        var etudiant = lire(envoyer(admin, post("/api/admin/etudiants"), """
                {"matricule":"CSR-01","nom":"Test","prenom":"Étudiant","email":"csr-etudiant@example.test",
                 "classe":"GL3","motDePasseInitial":"%s"}
                """.formatted(MOT_DE_PASSE)).andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.motDePasseInitial").doesNotExist()));
        var enseignant = lire(envoyer(admin, post("/api/admin/enseignants"), """
                {"nom":"Test","prenom":"Encadrant","email":"csr-enseignant@example.test",
                 "specialite":"Java","motDePasseInitial":"%s"}
                """.formatted(MOT_DE_PASSE)).andExpect(status().isCreated()));
        var entreprise = lire(envoyer(admin, post("/api/admin/entreprises"), """
                {"raisonSociale":"Entreprise CSR"}
                """).andExpect(status().isCreated()));
        var stage = lire(envoyer(admin, post("/api/admin/stages"), """
                {"etudiantId":%d,"entrepriseId":%d,"sujet":"Démo CSR","dateDebut":"2027-03-01","dateFin":"2027-06-01"}
                """.formatted(etudiant.get("id").asLong(), entreprise.get("id").asLong()))
                .andExpect(status().isCreated()));
        String route = "/api/admin/stages/" + stage.get("id").asLong();
        envoyer(admin, put(route + "/affectation"), "{\"enseignantId\":" + enseignant.get("id").asLong() + "}")
                .andExpect(status().isOk());
        envoyer(admin, post(route + "/demarrage")).andExpect(status().isOk())
                .andExpect(jsonPath("$.etat").value("EN_COURS"));
        envoyer(admin, get(route + "/historique")).andExpect(jsonPath("$[0].evenement").value("DEMARRAGE"));
        envoyer(admin, get("/api/admin/statistiques")).andExpect(jsonPath("$.enCours").value(1));
        erreur(envoyer(admin, delete(route)), 409, "CONFLIT");

        var enseignantJwt = ouvrirJwt("csr-enseignant@example.test");
        envoyer(enseignantJwt, get("/api/stages")).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(stage.get("id").asInt()));
        erreur(envoyer(enseignantJwt, get("/api/admin/statistiques")), 403, "ACCES_INTERDIT");
        String compte = "/api/admin/comptes/" + etudiant.get("compteId").asLong() + "/activation";
        erreur(envoyer(admin, put(compte), "{\"actif\":false}"), 409, "CONFLIT");
    }
}
