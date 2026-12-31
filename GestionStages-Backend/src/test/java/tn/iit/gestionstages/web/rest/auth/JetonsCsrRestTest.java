package tn.iit.gestionstages.web.rest.auth;

import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import tn.iit.gestionstages.metier.enums.Role;
import tn.iit.gestionstages.repository.RevocationsCsr;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JetonsCsrRestTest {
    @Test
    void expirationEtRevocationPortentSurLeJetonEmis() {
        Clock horloge = mock(Clock.class);
        Instant emission = Instant.now();
        when(horloge.instant()).thenReturn(emission);
        var revocations = mock(RevocationsCsr.class);
        var service = new JetonsCsr(cle(1), revocations, horloge);
        String premier = service.emettre(5L, Role.ENSEIGNANT);
        String second = service.emettre(5L, Role.ENSEIGNANT);

        var contenu = service.verifier(premier).orElseThrow();
        service.revoquer(contenu);
        org.mockito.Mockito.verify(revocations).ajouter(contenu.jti().toString(), contenu.exp(), emission.getEpochSecond());
        when(revocations.existe(contenu.jti().toString())).thenReturn(true);
        assertThat(service.verifier(premier)).isEmpty();
        when(horloge.instant()).thenReturn(Instant.ofEpochSecond(emission.plus(JetonsCsr.DUREE).getEpochSecond() - 1));
        assertThat(service.verifier(second)).isPresent();
        when(horloge.instant()).thenReturn(emission.plus(JetonsCsr.DUREE));
        assertThat(service.verifier(second)).isEmpty();
    }

    @Test
    void laMemeClePermetLaVerificationDansUneAutreInstance() {
        var revocations = mock(RevocationsCsr.class);
        var premierProcessus = new JetonsCsr(cle(1), revocations);
        var secondProcessus = new JetonsCsr(cle(1), revocations);
        var autreCle = new JetonsCsr(cle(2), revocations);
        String jeton = premierProcessus.emettre(7L, Role.ETUDIANT);

        assertThat(premierProcessus.verifier(jeton)).isPresent();
        assertThat(secondProcessus.verifier(jeton)).isPresent();
        assertThat(autreCle.verifier(jeton)).isEmpty();
    }

    private String cle(int valeur) {
        byte[] octets = new byte[32];
        java.util.Arrays.fill(octets, (byte) valeur);
        return Base64.getEncoder().encodeToString(octets);
    }
}
