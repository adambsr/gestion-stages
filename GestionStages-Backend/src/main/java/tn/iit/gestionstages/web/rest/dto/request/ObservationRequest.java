package tn.iit.gestionstages.web.rest.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.iit.gestionstages.metier.enums.TypeObservation;

public record ObservationRequest(@NotNull TypeObservation type, @NotBlank String contenu) {
}
