package com.info.commun;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.codehaus.jackson.JsonNode;

/**
 * Crée et vérifie les jetons JWT signés en HS256 : entete.contenu.signature, chaque partie en Base64.
 * Le contenu est lisible par tous, mais personne ne peut le modifier sans connaître le secret.
 */
public final class Jeton {

    /** Secret de démonstration. En production, on définit la variable d'environnement JWT_SECRET. */
    private static final String SECRET = Config.lire("jwt.secret", "rihla-secret-de-demonstration-a-remplacer");

    private Jeton() {
    }

    public static String creer(Utilisateur u, int minutes) {
        Map<String, Object> contenu = new LinkedHashMap<>();
        contenu.put("sub", u.getName());
        contenu.put("id", u.getId());
        contenu.put("role", u.getRole());
        contenu.put("exp", System.currentTimeMillis() / 1000 + minutes * 60L);
        String debut = encoder("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8))
                + "." + encoder(json(contenu));
        return debut + "." + encoder(signer(debut));
    }

    /** Vérifie la signature et la date d'expiration, puis renvoie l'utilisateur. */
    public static Utilisateur lire(String jeton) {
        String[] parties = jeton.split("\\.");
        if (parties.length != 3) {
            throw refus("Le jeton n'est pas valide.");
        }
        try {
            byte[] attendue = signer(parties[0] + "." + parties[1]);
            // isEqual compare toujours toute la longueur : le temps de réponse ne révèle rien
            if (!MessageDigest.isEqual(attendue, Base64.getUrlDecoder().decode(parties[2]))) {
                throw refus("La signature du jeton n'est pas valide.");
            }
            JsonNode c = JsonConfig.mapper().readTree(
                    new String(Base64.getUrlDecoder().decode(parties[1]), StandardCharsets.UTF_8));
            if (c.path("exp").asLong() < System.currentTimeMillis() / 1000) {
                throw refus("Votre session a expiré. Reconnectez-vous.");
            }
            Long id = c.path("id").isNumber() ? c.path("id").asLong() : null;
            return new Utilisateur(id, c.path("sub").asText(), c.path("role").asText());
        } catch (IOException | IllegalArgumentException e) {
            throw refus("Le jeton n'est pas valide.");
        }
    }

    private static MetierException refus(String message) {
        return new MetierException(401, "JETON_INVALIDE", message, null);
    }

    private static byte[] signer(String texte) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return mac.doFinal(texte.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 indisponible", e);
        }
    }

    private static byte[] json(Map<String, Object> contenu) {
        try {
            return JsonConfig.mapper().writeValueAsBytes(contenu);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String encoder(byte[] octets) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(octets);
    }
}
