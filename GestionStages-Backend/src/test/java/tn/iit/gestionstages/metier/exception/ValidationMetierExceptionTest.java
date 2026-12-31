package tn.iit.gestionstages.metier.exception;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValidationMetierExceptionTest {

    @Test
    void preservesFieldErrorsWhenTheOriginalMapChanges() {
        Map<String, String> champs = new HashMap<>();
        champs.put("sujet", "Le sujet est obligatoire.");
        ValidationMetierException exception = new ValidationMetierException("Données invalides.", champs);

        champs.clear();

        assertThat(exception.getMessage()).isEqualTo("Données invalides.");
        assertThat(exception.getChamps()).containsEntry("sujet", "Le sujet est obligatoire.");
        assertThatThrownBy(() -> exception.getChamps().put("autre", "Erreur"))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void supportsAnErrorWithoutAField() {
        assertThat(new ValidationMetierException("Données invalides.").getChamps()).isEmpty();
    }
}
