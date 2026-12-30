package tn.iit.gestionstages.web.rest.dto.request;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record ReunionRequest(@NotNull @JsonDeserialize(using = DateHeureLocaleDeserializer.class)
                             LocalDateTime dateHeure, @NotBlank String objet, String compteRendu) {
}
