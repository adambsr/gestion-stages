package tn.iit.gestionstages.web.rest.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ValidationRequest(@NotNull @Positive Long declarationId) {
}
