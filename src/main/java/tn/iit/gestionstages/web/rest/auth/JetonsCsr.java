package tn.iit.gestionstages.web.rest.auth;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;
import tn.iit.gestionstages.metier.enums.Role;
import tn.iit.gestionstages.repository.RevocationsCsr;

@Component
class JetonsCsr {
    static final Duration DUREE = Duration.ofMinutes(15);
    private static final String EMETTEUR = "gestion-stages";
    private static final String AUDIENCE = "gestion-stages-csr";

    private final NimbusJwtEncoder encodeur;
    private final NimbusJwtDecoder decodeur;
    private final RevocationsCsr revocations;
    private final Clock horloge;
    private final SecureRandom alea = new SecureRandom();

    @Autowired
    JetonsCsr(@Value("${gestion-stages.csr.cle:}") String cle, RevocationsCsr revocations) {
        this(cle, revocations, Clock.systemUTC());
    }

    JetonsCsr(String cle, RevocationsCsr revocations, Clock horloge) {
        byte[] octets;
        try {
            octets = Base64.getDecoder().decode(cle);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("La cle CSR doit etre encodee en Base64.");
        }
        if (octets.length < 32) {
            throw new IllegalStateException("Configurer GESTION_STAGES_CSR_CLE avec au moins 32 octets en Base64.");
        }
        var secret = new SecretKeySpec(octets, "HmacSHA256");
        this.encodeur = new NimbusJwtEncoder(new ImmutableSecret<>(secret));
        this.decodeur = NimbusJwtDecoder.withSecretKey(secret).macAlgorithm(MacAlgorithm.HS256).build();
        this.decodeur.setJwtValidator(JwtValidators.createDefaultWithIssuer(EMETTEUR));
        this.revocations = revocations;
        this.horloge = horloge;
    }

    String emettre(Long compteId, Role role) {
        var maintenant = horloge.instant();
        var claims = JwtClaimsSet.builder().issuer(EMETTEUR).audience(List.of(AUDIENCE))
                .subject(compteId.toString()).id(UUID.randomUUID().toString())
                .issuedAt(maintenant).expiresAt(maintenant.plus(DUREE))
                .claim("role", role.name()).claim("csrf", nouveauJetonCsrf()).build();
        return encodeur.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    private String nouveauJetonCsrf() {
        byte[] octets = new byte[32];
        alea.nextBytes(octets);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
    }

    Optional<Contenu> verifier(String jeton) {
        if (jeton == null || jeton.length() > 2048) return Optional.empty();
        Contenu contenu;
        try {
            var jwt = decodeur.decode(jeton);
            String csrf = jwt.getClaimAsString("csrf");
            long compteId = Long.parseLong(jwt.getSubject());
            if (!List.of(AUDIENCE).equals(jwt.getAudience()) || compteId <= 0 || jwt.getId() == null
                    || jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(horloge.instant())
                    || csrf == null || csrf.length() != 43) {
                return Optional.empty();
            }
            contenu = new Contenu(compteId, jwt.getExpiresAt().getEpochSecond(), UUID.fromString(jwt.getId()),
                    Role.valueOf(jwt.getClaimAsString("role")), csrf);
        } catch (JwtException | IllegalArgumentException | NullPointerException ex) {
            return Optional.empty();
        }
        return revocations.existe(contenu.jti().toString()) ? Optional.empty() : Optional.of(contenu);
    }

    void revoquer(Contenu contenu) {
        long maintenant = horloge.instant().getEpochSecond();
        if (contenu.exp() > maintenant) revocations.ajouter(contenu.jti().toString(), contenu.exp(), maintenant);
    }

    record Contenu(Long compteId, long exp, UUID jti, Role role, String csrf) {}
}
