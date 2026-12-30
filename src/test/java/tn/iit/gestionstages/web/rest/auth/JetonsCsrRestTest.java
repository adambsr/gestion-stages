package tn.iit.gestionstages.web.rest.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import tn.iit.gestionstages.metier.enums.Role;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JetonsCsrRestTest {
    @Test
    void expirationEtRevocationPortentSurLeJetonEmis() {
        Clock horloge = mock(Clock.class);
        Instant emission = Instant.parse("2027-03-12T10:00:00Z");
        when(horloge.instant()).thenReturn(emission);
        var service = new JetonsCsr(new ObjectMapper(), horloge);
        String premier = service.emettre(5L, Role.ENSEIGNANT);
        String second = service.emettre(5L, Role.ENSEIGNANT);

        service.revoquer(service.verifier(premier).orElseThrow());
        assertThat(service.verifier(premier)).isEmpty();
        when(horloge.instant()).thenReturn(emission.plus(JetonsCsr.DUREE).minusSeconds(1));
        assertThat(service.verifier(second)).isPresent();
        when(horloge.instant()).thenReturn(emission.plus(JetonsCsr.DUREE));
        assertThat(service.verifier(second)).isEmpty();
    }

    @Test
    void unJetonNeSurvitPasAuRedemarrageDuPrototype() {
        var premierProcessus = new JetonsCsr(new ObjectMapper());
        var secondProcessus = new JetonsCsr(new ObjectMapper());
        String jeton = premierProcessus.emettre(7L, Role.ETUDIANT);

        assertThat(premierProcessus.verifier(jeton)).isPresent();
        assertThat(secondProcessus.verifier(jeton)).isEmpty();
    }
}
