package tn.iit.gestionstages.metier.dto;

import java.time.LocalDate;
import tn.iit.gestionstages.metier.enums.*;

public record StageVue(Long id, Long etudiantId, String matriculeEtudiant,
                      String nomEtudiant, String prenomEtudiant, Long entrepriseId,
                      String raisonSociale, Long enseignantId, String nomEnseignant,
                      String prenomEnseignant, String sujet, LocalDate dateDebut,
                      LocalDate dateFin, EtatStage etat, int nombreEtapesValidees,
                      int nombreEtapes) {}
