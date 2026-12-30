package com.info.commun;

import java.util.logging.Level;
import java.util.logging.Logger;

import javax.ws.rs.WebApplicationException;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;
import javax.ws.rs.ext.ExceptionMapper;
import javax.ws.rs.ext.Provider;

import org.codehaus.jackson.JsonProcessingException;

/** Transforme toute exception en réponse HTTP : un code correct et un corps JSON. */
@Provider
public class ErreurMapper implements ExceptionMapper<Throwable> {

    @Context
    private SecurityContext securite;

    private static final Logger LOG = Logger.getLogger(ErreurMapper.class.getName());

    @Override
    public Response toResponse(Throwable e) {
        if (e instanceof MetierException) {
            MetierException m = (MetierException) e;
            return reponse(m.getStatut(), new ErreurApi(m.getCode(), m.getMessage(), m.getRessource()));
        }
        if (e instanceof JsonProcessingException) {
            return reponse(400, new ErreurApi("JSON_INVALIDE", "Le corps de la requête n'est pas un JSON valide.", null));
        }
        if (e instanceof WebApplicationException) {
            int statut = ((WebApplicationException) e).getResponse().getStatus();
            if (statut == 403 && securite.getUserPrincipal() == null) {
                statut = 401; // Personne n'est connecté : il faut d'abord s'identifier
            }
            return reponse(statut, new ErreurApi(code(statut), texte(statut), null));
        }
        LOG.log(Level.SEVERE, "Erreur inattendue", e);
        return reponse(500, new ErreurApi("ERREUR_INTERNE", "Erreur inattendue du serveur.", null));
    }

    private static String code(int statut) {
        switch (statut) {
            case 401: return "NON_CONNECTE";
            case 403: return "ACCES_REFUSE";
            case 404: return "INTROUVABLE";
            default: return "HTTP_" + statut;
        }
    }

    private static String texte(int statut) {
        switch (statut) {
            case 401: return "Connectez-vous pour faire cette action.";
            case 403: return "Votre compte n'a pas le droit de faire cette action.";
            case 404: return "Cette adresse ne correspond à aucune ressource.";
            case 405: return "Cette méthode HTTP n'est pas permise sur cette ressource.";
            case 415: return "Le corps doit être envoyé en application/json.";
            default: return "Requête refusée.";
        }
    }

    private static Response reponse(int statut, ErreurApi corps) {
        Response.ResponseBuilder r = Response.status(statut).entity(corps)
                .type(MediaType.APPLICATION_JSON + ";charset=UTF-8");
        return statut == 401 ? r.header("WWW-Authenticate", "Bearer").build() : r.build();
    }
}
