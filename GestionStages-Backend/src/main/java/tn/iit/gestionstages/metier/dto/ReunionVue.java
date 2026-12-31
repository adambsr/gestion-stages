package tn.iit.gestionstages.metier.dto;

import java.time.LocalDateTime;
import tn.iit.gestionstages.metier.enums.*;

public record ReunionVue(Long id, Long stageId, Long enseignantId, String auteur,
                        LocalDateTime dateHeure, String objet, String compteRendu) {}
