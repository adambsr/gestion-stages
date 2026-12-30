package tn.iit.gestionstages.web.rest.dto.request;

import jakarta.validation.constraints.NotBlank;

public record AvancementRequest(@NotBlank String description) {
}
