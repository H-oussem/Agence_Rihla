package com.info.commun;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

import javax.ws.rs.core.MediaType;

import com.sun.jersey.api.client.ClientResponse;

/**
 * Publie les événements sans bloquer l'émetteur.
 * Les abonnés sont donnés par la clé "evenements.abonnes" de config.properties.
 * La file d'attente est en mémoire : RabbitMQ serait l'étape suivante pour ne rien perdre
 * si le service s'arrête.
 */
public final class EditeurEvenements {

    private static final Logger LOG = Logger.getLogger(EditeurEvenements.class.getName());
    private static final int ESSAIS = 3;
    private static final ExecutorService FILE = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "evenements");
        t.setDaemon(true);
        return t;
    });

    private EditeurEvenements() {
    }

    public static void publier(Evenement evenement) {
        for (String abonne : Config.lire("evenements.abonnes", "").split(",")) {
            if (!abonne.trim().isEmpty()) {
                FILE.submit(() -> envoyer(abonne.trim(), evenement));
            }
        }
    }

    public static void arreter() {
        FILE.shutdown();
    }

    private static void envoyer(String url, Evenement evenement) {
        for (int essai = 1; essai <= ESSAIS; essai++) {
            try {
                ClientResponse r = ClientRest.client().resource(url)
                        .type(MediaType.APPLICATION_JSON).post(ClientResponse.class, evenement);
                r.close();
                if (r.getStatus() < 300) {
                    return;
                }
                LOG.warning(evenement.getEvent() + " refusé par " + url + " : HTTP " + r.getStatus());
            } catch (RuntimeException e) {
                LOG.warning(evenement.getEvent() + ", essai " + essai + " : " + url + " ne repond pas");
            }
            try {
                Thread.sleep(1000L * essai);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        LOG.severe(evenement.getEvent() + " abandonné pour " + url);
    }
}
