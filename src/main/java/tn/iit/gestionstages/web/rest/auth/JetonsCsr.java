package tn.iit.gestionstages.web.rest.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import tn.iit.gestionstages.metier.enums.Role;

/** Les jetons et révocations sont limités à l'instance locale qui les a émis. */
@Component
@Profile("csr-jwt-local")
class JetonsCsr {
    static final Duration DUREE = Duration.ofMinutes(15);
    private static final String HMAC = "HmacSHA256";
    private static final Base64.Encoder ENCODEUR = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODEUR = Base64.getUrlDecoder();
    private static final String ENTETE = ENCODEUR.encodeToString(
            "{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.US_ASCII));
    private static final String EMETTEUR = "gestion-stages-local";
    private static final String AUDIENCE = "gestion-stages-csr";

    private final ObjectMapper json;
    private final Clock horloge;
    private final SecureRandom alea = new SecureRandom();
    private final SecretKeySpec cle;
    private final ConcurrentHashMap<UUID, Long> revoques = new ConcurrentHashMap<>();

    @Autowired
    JetonsCsr(ObjectMapper json) {
        this(json, Clock.systemUTC());
    }

    JetonsCsr(ObjectMapper json, Clock horloge) {
        this.json = json;
        this.horloge = horloge;
        byte[] octets = new byte[32];
        alea.nextBytes(octets);
        cle = new SecretKeySpec(octets, HMAC);
    }

    String emettre(Long compteId, Role role) {
        byte[] csrf = new byte[32];
        alea.nextBytes(csrf);
        var contenu = new Contenu(EMETTEUR, AUDIENCE, compteId.toString(),
                horloge.instant().plus(DUREE).getEpochSecond(), UUID.randomUUID(), role, ENCODEUR.encodeToString(csrf));
        try {
            String donnees = ENTETE + "." + ENCODEUR.encodeToString(json.writeValueAsBytes(contenu));
            return donnees + "." + ENCODEUR.encodeToString(signer(donnees));
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'émettre le jeton CSR.", e);
        }
    }

    Optional<Contenu> verifier(String jeton) {
        if (jeton == null || jeton.length() > 2048) return Optional.empty();
        String[] parties = jeton.split("\\.", -1);
        if (parties.length != 3 || !ENTETE.equals(parties[0])) return Optional.empty();

        try {
            String donnees = parties[0] + "." + parties[1];
            byte[] signature = DECODEUR.decode(parties[2]);
            if (!ENCODEUR.encodeToString(signature).equals(parties[2])
                    || !MessageDigest.isEqual(signer(donnees), signature)) {
                return Optional.empty();
            }
            Contenu contenu = json.readValue(DECODEUR.decode(parties[1]), Contenu.class);
            if (contenu == null || !EMETTEUR.equals(contenu.iss()) || !AUDIENCE.equals(contenu.aud())
                    || contenu.exp() <= horloge.instant().getEpochSecond()
                    || contenu.jti() == null || revoques.containsKey(contenu.jti())
                    || (contenu.role() != Role.ENSEIGNANT && contenu.role() != Role.ETUDIANT)
                    || contenu.sub() == null || Long.parseLong(contenu.sub()) <= 0
                    || contenu.csrf() == null || contenu.csrf().length() != 43) {
                return Optional.empty();
            }
            return Optional.of(contenu);
        } catch (IOException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    void revoquer(Contenu contenu) {
        long maintenant = horloge.instant().getEpochSecond();
        revoques.values().removeIf(expiration -> expiration <= maintenant);
        if (contenu.exp() > maintenant) revoques.put(contenu.jti(), contenu.exp());
    }

    private byte[] signer(String donnees) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(cle);
            return mac.doFinal(donnees.getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Signature locale CSR indisponible.", e);
        }
    }

    record Contenu(String iss, String aud, String sub, long exp, UUID jti, Role role, String csrf) {}
}
