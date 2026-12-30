package com.info.commun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.junit.Test;

public class JetonTest {

    private final Utilisateur amira = new Utilisateur(7L, "amira@exemple.tn", Utilisateur.CLIENT);

    @Test
    public void relitCeQuiAEteSigne() {
        Utilisateur lu = Jeton.lire(Jeton.creer(amira, 10));
        assertEquals(Long.valueOf(7), lu.getId());
        assertEquals("amira@exemple.tn", lu.getName());
        assertEquals("CLIENT", lu.getRole());
    }

    @Test
    public void refuseUnRoleModifie() {
        String[] p = Jeton.creer(amira, 10).split("\\.");
        String contenu = new String(Base64.getUrlDecoder().decode(p[1]), StandardCharsets.UTF_8).replace("CLIENT", "AGENT");
        String faux = Base64.getUrlEncoder().withoutPadding().encodeToString(contenu.getBytes(StandardCharsets.UTF_8));
        refuse(p[0] + "." + faux + "." + p[2]);
    }

    @Test
    public void refuseUnJetonExpire() {
        refuse(Jeton.creer(amira, -1));
    }

    @Test
    public void refuseUnTexteQuelconque() {
        refuse("bonjour");
        refuse("a.b.c");
    }

    private static void refuse(String jeton) {
        try {
            Jeton.lire(jeton);
        } catch (MetierException e) {
            assertEquals(401, e.getStatut());
            return;
        }
        fail("Le jeton devait être refusé");
    }
}
