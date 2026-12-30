package com.info.voyage.partenaire;

import java.io.IOException;
import java.util.function.Supplier;

import javax.ws.rs.core.MediaType;

import org.codehaus.jackson.JsonNode;

import com.info.commun.ClientRest;
import com.info.commun.JsonConfig;
import com.info.commun.MetierException;
import com.sun.jersey.api.client.ClientHandlerException;
import com.sun.jersey.api.client.ClientResponse;
import com.sun.jersey.api.client.WebResource;

/**
 * Appelle un service REST en supposant qu'il peut tomber :
 * délai maximum, une seconde tentative, puis ServiceIndisponibleException.
 */
public class AppelRest {

    private static final int TENTATIVES = 2;

    private final String service;
    private final String base;

    public AppelRest(String service, String base) {
        this.service = service;
        this.base = base;
    }

    public JsonNode get(String chemin) {
        return lire(() -> requete(chemin).get(ClientResponse.class));
    }

    public JsonNode post(String chemin, Object corps) {
        return lire(() -> requete(chemin).post(ClientResponse.class, corps));
    }

    public JsonNode put(String chemin, Object corps) {
        return lire(() -> requete(chemin).put(ClientResponse.class, corps));
    }

    public void delete(String chemin) {
        lire(() -> requete(chemin).delete(ClientResponse.class));
    }

    private WebResource.Builder requete(String chemin) {
        return ClientRest.client().resource(base + chemin)
                .accept(MediaType.APPLICATION_JSON).type(MediaType.APPLICATION_JSON);
    }

    private JsonNode lire(Supplier<ClientResponse> appel) {
        Liaisons.verifier(service);
        for (int essai = 1; ; essai++) {
            try {
                return interpreter(appel.get());
            } catch (ClientHandlerException e) {
                // Connexion refusée ou délai dépassé
                if (essai == TENTATIVES) {
                    throw new ServiceIndisponibleException(service);
                }
            }
        }
    }

    private JsonNode interpreter(ClientResponse r) {
        int statut = r.getStatus();
        if (statut == 204) {
            r.close();
            return null;
        }
        String texte = r.getEntity(String.class);
        JsonNode json;
        try {
            json = JsonConfig.mapper().readTree(texte);
        } catch (IOException e) {
            // Du HTML au lieu du JSON : Tomcat répond à la place d'un service arrêté
            throw new ServiceIndisponibleException(service);
        }
        if (statut >= 500 || json == null) {
            throw new ServiceIndisponibleException(service);
        }
        if (statut >= 400) {
            throw new MetierException(statut, json.path("code").asText(), json.path("message").asText(), null);
        }
        return json;
    }
}
