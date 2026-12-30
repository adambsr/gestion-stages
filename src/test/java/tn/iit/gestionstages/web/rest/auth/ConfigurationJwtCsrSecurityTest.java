package tn.iit.gestionstages.web.rest.auth;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConfigurationJwtCsrSecurityTest {
    @Test
    void accepteLesVariablesComposePourLeConteneurLocal() {
        var environnement = new MockEnvironment();
        environnement.setActiveProfiles("docker");
        environnement.getPropertySources().addFirst(new SystemEnvironmentPropertySource("compose", Map.of(
                "SERVER_ADDRESS", "0.0.0.0",
                "GESTION_STAGES_CSR_HTTP_LOCAL", "true")));

        assertThatCode(() -> new ConfigurationJwtCsr(environnement)).doesNotThrowAnyException();

        environnement.setActiveProfiles("local");
        assertThatThrownBy(() -> new ConfigurationJwtCsr(environnement))
                .isInstanceOf(IllegalStateException.class);
    }
}
