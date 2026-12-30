package com.info.commun;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Lit la configuration du service.
 * Ordre de priorité : variable d'environnement, puis fichier config.properties du service.
 * Exemple : la clé "db.password" peut être remplacée par la variable DB_PASSWORD.
 */
public final class Config {

    private static final Properties FICHIER = new Properties();

    static {
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (in != null) {
                FICHIER.load(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException("config.properties illisible", e);
        }
    }

    private Config() {
    }

    public static String lire(String cle, String defaut) {
        String env = System.getenv(cle.toUpperCase().replace('.', '_').replace('-', '_'));
        return env != null ? env : FICHIER.getProperty(cle, defaut);
    }
}
