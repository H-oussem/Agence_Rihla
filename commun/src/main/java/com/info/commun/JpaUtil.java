package com.info.commun;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.EntityTransaction;
import javax.persistence.Persistence;

/**
 * Remplace la classe ConnexionDB du TP2 : au lieu d'une connexion JDBC unique,
 * on garde une EntityManagerFactory unique, construite à partir de persistence.xml.
 */
public final class JpaUtil {

    private static EntityManagerFactory fabrique;

    private JpaUtil() {
    }

    private static synchronized EntityManagerFactory getFabrique() {
        if (fabrique == null) {
            Map<String, String> reglages = new HashMap<>();
            // L'utilisateur et le mot de passe MySQL peuvent venir de l'environnement
            remplacer(reglages, "javax.persistence.jdbc.user", Config.lire("db.user", null));
            remplacer(reglages, "javax.persistence.jdbc.password", Config.lire("db.password", null));
            fabrique = Persistence.createEntityManagerFactory("rihlaPU", reglages);
        }
        return fabrique;
    }

    private static void remplacer(Map<String, String> reglages, String cle, String valeur) {
        if (valeur != null) {
            reglages.put(cle, valeur);
        }
    }

    /** Exécute une action dans une transaction : commit si tout va bien, rollback sinon. */
    public static <T> T executer(Function<EntityManager, T> action) {
        EntityManager em = getFabrique().createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            T resultat = action.apply(em);
            tx.commit();
            return resultat;
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public static synchronized void fermer() {
        if (fabrique != null) {
            fabrique.close();
            fabrique = null;
        }
    }
}
