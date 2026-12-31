package tn.iit.gestionstages.web.rest.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import tn.iit.gestionstages.metier.enums.EtatStage;

@JsonInclude(JsonInclude.Include.ALWAYS)
public record StageResponse(Long id, Long etudiantId, String matriculeEtudiant,
                            String nomEtudiant, String prenomEtudiant, Long entrepriseId,
                            String raisonSociale, Long enseignantId, String nomEnseignant,
                            String prenomEnseignant, String sujet, LocalDate dateDebut,
                            LocalDate dateFin, EtatStage etat, int nombreEtapesValidees,
                            int nombreEtapes) {
}
