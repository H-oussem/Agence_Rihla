package com.info.commun;

import com.sun.jersey.api.client.Client;
import com.sun.jersey.api.client.ClientRequest;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.config.ClientConfig;
import com.sun.jersey.api.client.config.DefaultClientConfig;
import com.sun.jersey.api.client.filter.ClientFilter;
import com.sun.jersey.api.json.JSONConfiguration;

/**
 * Client HTTP partagé pour appeler les autres services, avec un délai maximum d'attente.
 * Chaque appel porte un jeton de rôle SERVICE, valable cinq minutes.
 */
public final class ClientRest {

    private static final int CONNEXION_MS = 2000;
    private static final int LECTURE_MS = 5000;
    private static final Client CLIENT = creer();

    private ClientRest() {
    }

    private static Client creer() {
        ClientConfig config = new DefaultClientConfig();
        config.getFeatures().put(JSONConfiguration.FEATURE_POJO_MAPPING, true);
        config.getClasses().add(JsonConfig.class);
        Client client = Client.create(config);
        client.setConnectTimeout(CONNEXION_MS);
        client.setReadTimeout(LECTURE_MS);
        client.addFilter(new ClientFilter() {
            @Override
            public ClientResponse handle(ClientRequest requete) {
                String jeton = Jeton.creer(new Utilisateur(null, "service", Utilisateur.SERVICE), 5);
                requete.getHeaders().putSingle("Authorization", "Bearer " + jeton);
                return getNext().handle(requete);
            }
        });
        return client;
    }

    public static Client client() {
        return CLIENT;
    }
}
