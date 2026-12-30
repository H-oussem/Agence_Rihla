package com.info.voiture.resource;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.annotation.security.RolesAllowed;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.DefaultValue;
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
import javax.ws.rs.core.UriInfo;

import com.info.commun.JsonConfig;
import com.info.commun.MetierException;
import com.info.commun.Utilisateur;
import com.info.voiture.model.DemandeReservation;
import com.info.voiture.model.Voiture;
import com.info.voiture.model.Reservation;
import com.info.voiture.service.VoitureService;
import com.info.voiture.service.VoitureServiceImpl;

@Path("/")
@Produces(MediaType.APPLICATION_JSON + ";charset=UTF-8")
@Consumes(MediaType.APPLICATION_JSON)
public class RestRouter {

    @Context
    private UriInfo uri;

    private final VoitureService service = new VoitureServiceImpl();

    /** GET /api/voitures : tout le catalogue. Avec ville, debut et fin : seulement ce qui est libre. */
    @GET
    @Path("/voitures")
    public List<Voiture> getAll(@QueryParam("ville") String ville, @QueryParam("debut") String debut,
            @QueryParam("fin") String fin, @QueryParam("voyageurs") @DefaultValue("1") int voyageurs) {
        if (ville == null) {
            return service.getAllVoitures();
        }
        return service.rechercher(ville, JsonConfig.lireDate(debut), JsonConfig.lireDate(fin), voyageurs);
    }

    @GET
    @Path("/voitures/{id}")
    public Voiture getOne(@PathParam("id") Long id, @QueryParam("debut") String debut,
            @QueryParam("fin") String fin, @QueryParam("voyageurs") @DefaultValue("1") int voyageurs) {
        if (debut == null) {
            return service.getVoiture(id);
        }
        return service.estimer(id, JsonConfig.lireDate(debut), JsonConfig.lireDate(fin), voyageurs);
    }

    @POST
    @Path("/voitures")
    @RolesAllowed(Utilisateur.AGENT)
    public Response add(Voiture voiture) {
        Voiture cree = service.addVoiture(voiture);
        return Response.created(adresse("voitures/", cree.getId())).entity(cree).build();
    }

    @PUT
    @Path("/voitures/{id}")
    @RolesAllowed(Utilisateur.AGENT)
    public Voiture update(@PathParam("id") Long id, Voiture voiture) {
        return service.updateVoiture(id, voiture);
    }

    @DELETE
    @Path("/voitures/{id}")
    @RolesAllowed(Utilisateur.AGENT)
    public Response delete(@PathParam("id") Long id) {
        service.deleteVoiture(id);
        return Response.noContent().build();
    }

    @POST
    @Path("/voitures/{id}/reservations")
    @RolesAllowed({ Utilisateur.SERVICE, Utilisateur.AGENT })
    public Response reserver(@PathParam("id") Long id, DemandeReservation demande) {
        Reservation r = service.reserver(id, demande);
        return Response.created(adresse("reservations/", r.getId())).entity(r).build();
    }

    @GET
    @Path("/reservations/{id}")
    @RolesAllowed({ Utilisateur.SERVICE, Utilisateur.AGENT })
    public Reservation getReservation(@PathParam("id") Long id) {
        return service.getReservation(id);
    }

    /** PUT /api/reservations/8 avec {"statut":"CONFIRMEE"}. */
    @PUT
    @Path("/reservations/{id}")
    @RolesAllowed({ Utilisateur.SERVICE, Utilisateur.AGENT })
    public Reservation confirmer(@PathParam("id") Long id, Map<String, String> corps) {
        if (corps == null || !"CONFIRMEE".equals(corps.get("statut"))) {
            throw MetierException.invalide("Le seul changement permis est {\"statut\":\"CONFIRMEE\"}.");
        }
        return service.confirmer(id);
    }

    @DELETE
    @Path("/reservations/{id}")
    @RolesAllowed({ Utilisateur.SERVICE, Utilisateur.AGENT })
    public Response liberer(@PathParam("id") Long id) {
        service.liberer(id);
        return Response.noContent().build();
    }

    @GET
    @Path("/sante")
    public Map<String, String> sante() {
        return Collections.singletonMap("statut", "OK");
    }

    /** L'adresse complète de la ressource créée, pour l'en-tête Location. */
    private URI adresse(String collection, Long id) {
        return uri.getBaseUriBuilder().path(collection + id).build();
    }
}
