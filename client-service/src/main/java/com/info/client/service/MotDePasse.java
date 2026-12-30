package com.info.client.service;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Transforme un mot de passe en empreinte. Le sel rend deux empreintes du même mot de passe différentes,
 * et les répétitions rendent chaque essai lent pour un voleur de base de données.
 */
final class MotDePasse {

    private static final int REPETITIONS = 60000;
    private static final int TAILLE_BITS = 256;

    private MotDePasse() {
    }

    static String empreinte(String motDePasse) {
        byte[] sel = new byte[16];
        new SecureRandom().nextBytes(sel);
        return Base64.getEncoder().encodeToString(sel) + ":" + Base64.getEncoder().encodeToString(calculer(motDePasse, sel));
    }

    static boolean verifier(String motDePasse, String empreinte) {
        if (motDePasse == null || empreinte == null) {
            return false;
        }
        String[] p = empreinte.split(":");
        return MessageDigest.isEqual(calculer(motDePasse, Base64.getDecoder().decode(p[0])), Base64.getDecoder().decode(p[1]));
    }

    private static byte[] calculer(String motDePasse, byte[] sel) {
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(new PBEKeySpec(motDePasse.toCharArray(), sel, REPETITIONS, TAILLE_BITS)).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 indisponible", e);
        }
    }
}
