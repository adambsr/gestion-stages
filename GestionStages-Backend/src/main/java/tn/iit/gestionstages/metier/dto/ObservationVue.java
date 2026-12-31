package tn.iit.gestionstages.metier.dto;

import java.time.Instant;
import tn.iit.gestionstages.metier.enums.*;

public record ObservationVue(Long id, Long stageId, Long enseignantId, String auteur,
                            TypeObservation type, String contenu, Instant dateCreation) {}
