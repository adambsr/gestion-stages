package tn.iit.gestionstages.web.rest.dto.request;

import jakarta.validation.constraints.NotBlank;

public record LivrableRequest(@NotBlank String titre, String description, String lien) {
}
