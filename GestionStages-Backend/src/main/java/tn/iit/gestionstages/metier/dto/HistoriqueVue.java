package tn.iit.gestionstages.metier.dto;

import java.time.Instant;
import tn.iit.gestionstages.metier.enums.*;

public record HistoriqueVue(Long id, Long stageId, EvenementStage evenement,
                           String auteur, Role roleAuteur, Instant dateEvenement,
                           String detail, EtatStage ancienEtat, EtatStage nouvelEtat) {}
