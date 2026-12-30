package com.info.commun;

import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;

/** Au démarrage d'un service : ouvre la base et la remplit si elle est vide. */
public abstract class Demarrage implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(Demarrage.class.getName());

    /** Insère les données de départ quand la base est vide. */
    protected abstract void remplir();

    @Override
    public void contextInitialized(ServletContextEvent e) {
        try {
            remplir();
        } catch (RuntimeException ex) {
            // Le service démarre quand même : il répondra 500 tant que MySQL est arrêté
            LOG.log(Level.SEVERE, "Base de données indisponible. Vérifiez que MySQL est démarré.", ex);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent e) {
        EditeurEvenements.arreter();
        JpaUtil.fermer();
    }
}
