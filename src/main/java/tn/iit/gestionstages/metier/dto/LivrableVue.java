package tn.iit.gestionstages.metier.dto;

import java.time.Instant;
import tn.iit.gestionstages.metier.enums.*;

public record LivrableVue(Long id, Long stageId, Long etudiantId, String titre,
                         String description, String lien, Instant dateDepot) {}
