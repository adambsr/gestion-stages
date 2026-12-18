package tn.iit.gestionstages.metier.dto;

import java.time.Instant;
import tn.iit.gestionstages.metier.enums.*;

public record DeclarationVue(Long id, Long stageId, Long etapeId, Long etudiantId,
                            String description, Instant dateDeclaration) {}
