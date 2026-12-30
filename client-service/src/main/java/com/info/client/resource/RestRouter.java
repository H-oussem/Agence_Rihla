package com.info.client.resource;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.annotation.security.RolesAllowed;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.PUT;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;
import javax.ws.rs.core.UriInfo;

import com.info.client.model.Client;
import com.info.client.model.Identifiants;
import com.info.client.model.Inscription;
import com.info.client.service.ClientService;
import com.info.client.service.ClientServiceImpl;
import com.info.commun.MetierException;
import com.info.commun.Utilisateur;

@Path("/")
@Produces(MediaType.APPLICATION_JSON + ";charset=UTF-8")
@Consumes(MediaType.APPLICATION_JSON)
public class RestRouter {

    @Context
    private UriInfo uri;

    @Context
    private SecurityContext securite;

    private final ClientService service = new ClientServiceImpl();

    /** GET /api/clients ou GET /api/clients?email=amira@exemple.tn. */
    @GET
    @Path("/clients")
    @RolesAllowed(Utilisateur.AGENT)
    public List<Client> getAll(@QueryParam("email") String email) {
        return email == null ? service.getAllClients() : service.getClientsByEmail(email);
    }

    @GET
    @Path("/clients/{id}")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT, Utilisateur.SERVICE })
    public Client getOne(@PathParam("id") Long id) {
        verifierCompte(id);
        return service.getClient(id);
    }

    /** Inscription : ouverte à tous, toujours avec le rôle CLIENT. */
    @POST
    @Path("/clients")
    public Response add(Inscription demande) {
        Client cree = service.addClient(demande, Utilisateur.CLIENT);
        return Response.created(adresse("clients/", cree.getId())).entity(cree).build();
    }

    /** Connexion : on crée une session, donc POST et 201. Le corps contient le jeton JWT. */
    @POST
    @Path("/sessions")
    public Response connecter(Identifiants identifiants) {
        return Response.status(201).entity(service.ouvrirSession(identifiants)).build();
    }

    @PUT
    @Path("/clients/{id}")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT })
    public Client update(@PathParam("id") Long id, Inscription demande) {
        verifierCompte(id);
        return service.updateClient(id, demande);
    }

    @DELETE
    @Path("/clients/{id}")
    @RolesAllowed(Utilisateur.AGENT)
    public Response delete(@PathParam("id") Long id) {
        service.deleteClient(id);
        return Response.noContent().build();
    }

    @GET
    @Path("/sante")
    public Map<String, String> sante() {
        return Collections.singletonMap("statut", "OK");
    }

    /** Un client ne touche qu'à son propre compte. */
    private void verifierCompte(Long id) {
        Utilisateur u = (Utilisateur) securite.getUserPrincipal();
        if (u.estClient() && !u.getId().equals(id)) {
            throw new MetierException(403, "ACCES_REFUSE", "Ce compte n'est pas le vôtre.", null);
        }
    }

    /** L'adresse complète de la ressource créée, pour l'en-tête Location. */
    private URI adresse(String collection, Long id) {
        return uri.getBaseUriBuilder().path(collection + id).build();
    }
}
