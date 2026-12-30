package com.info.voyage.resource;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Collection;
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

import com.info.commun.Evenement;
import com.info.commun.MetierException;
import com.info.commun.Utilisateur;
import com.info.voyage.facturation.Facture;
import com.info.voyage.model.DemandeVoyage;
import com.info.voyage.model.Etape;
import com.info.voyage.model.Prestation;
import com.info.voyage.model.Voyage;
import com.info.voyage.partenaire.Liaisons;
import com.info.voyage.partenaire.Offre;
import com.info.voyage.service.VoyageService;
import com.info.voyage.service.VoyageServiceImpl;

@Path("/")
@Produces(MediaType.APPLICATION_JSON + ";charset=UTF-8")
@Consumes(MediaType.APPLICATION_JSON)
public class RestRouter {

    @Context
    private UriInfo uri;

    @Context
    private SecurityContext securite;

    private final VoyageService service = new VoyageServiceImpl();

    /** Un client voit ses voyages. Un agent voit tout, ou GET /api/voyages?clientId=1. */
    @GET
    @Path("/voyages")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT })
    public List<Voyage> getAll(@QueryParam("clientId") Long clientId) {
        Utilisateur u = utilisateur();
        return service.getAllVoyages(u.estClient() ? u.getId() : clientId);
    }

    @GET
    @Path("/voyages/{id}")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT })
    public Voyage getOne(@PathParam("id") Long id) {
        return autorise(id);
    }

    @GET
    @Path("/voyages/{id}/prestations")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT })
    public Collection<Prestation> getPrestations(@PathParam("id") Long id) {
        return autorise(id).getPrestations();
    }

    @GET
    @Path("/voyages/{id}/etapes")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT })
    public Collection<Etape> getEtapes(@PathParam("id") Long id) {
        return autorise(id).getEtapes();
    }

    /** Le document SOAP de la facturation, traduit en JSON. */
    @GET
    @Path("/voyages/{id}/facture")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT })
    public Facture getFacture(@PathParam("id") Long id) {
        autorise(id);
        return service.getFacture(id);
    }

    /** Un agent émet la facture qui avait échoué pendant la réservation. */
    @POST
    @Path("/voyages/{id}/facture")
    @RolesAllowed(Utilisateur.AGENT)
    public Response addFacture(@PathParam("id") Long id) {
        Facture f = service.addFacture(id);
        return Response.created(uri.getAbsolutePath()).entity(f).build();
    }

    /** Un agent relance la réparation : {"supplementMax": 800} est ce que l'agence accepte de payer. */
    @POST
    @Path("/voyages/{id}/reparations")
    @RolesAllowed(Utilisateur.AGENT)
    public Voyage reparer(@PathParam("id") Long id, Map<String, BigDecimal> corps) {
        return service.reparer(id, corps == null ? null : corps.get("supplementMax"));
    }

    /** Après une réparation, ce que le client peut préférer. La première offre est celle qui est gardée. */
    @GET
    @Path("/voyages/{id}/prestations/{prestationId}/equivalents")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT })
    public List<Offre> getEquivalents(@PathParam("id") Long id, @PathParam("prestationId") Long prestationId) {
        autorise(id);
        return service.getEquivalents(id, prestationId);
    }

    /** Le choix du client : {"offreId": 4}. */
    @PUT
    @Path("/voyages/{id}/prestations/{prestationId}")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT })
    public Voyage choisir(@PathParam("id") Long id, @PathParam("prestationId") Long prestationId,
            Map<String, Long> corps) {
        autorise(id);
        return service.choisir(id, prestationId, corps == null ? null : corps.get("offreId"));
    }

    /** Les liaisons coupées pour la démonstration. */
    @GET
    @Path("/coupures")
    @RolesAllowed(Utilisateur.AGENT)
    public Collection<String> coupures() {
        return Liaisons.coupees();
    }

    /** Coupe la liaison vers un service : voyage-service le croit en panne. */
    @PUT
    @Path("/coupures/{service}")
    @RolesAllowed(Utilisateur.AGENT)
    public Response couper(@PathParam("service") String nom) {
        Liaisons.couper(nom);
        return Response.noContent().build();
    }

    @DELETE
    @Path("/coupures/{service}")
    @RolesAllowed(Utilisateur.AGENT)
    public Response retablir(@PathParam("service") String nom) {
        Liaisons.retablir(nom);
        return Response.noContent().build();
    }

    /** Lance la saga : 201 si le voyage est confirmé, 409 ou 503 avec l'explication sinon. */
    @POST
    @Path("/voyages")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT })
    public Response add(DemandeVoyage demande) {
        if (demande != null && utilisateur().estClient()) {
            demande.setClientId(utilisateur().getId()); // Le jeton fait foi, pas le corps de la requête
        }
        Voyage v = service.addVoyage(demande);
        return Response.created(adresse("voyages/", v.getId())).entity(v).build();
    }

    @DELETE
    @Path("/voyages/{id}")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT })
    public Response delete(@PathParam("id") Long id) {
        autorise(id);
        service.deleteVoyage(id);
        return Response.noContent().build();
    }

    /** Reçoit les événements des services partenaires. 202 : la réparation se fait en arrière-plan. */
    @POST
    @Path("/evenements")
    @RolesAllowed({ Utilisateur.SERVICE, Utilisateur.AGENT })
    public Response recevoir(Evenement evenement) {
        service.traiter(evenement);
        return Response.status(202).build();
    }

    @GET
    @Path("/services")
    public Map<String, Boolean> services() {
        return service.etatDesServices();
    }

    @GET
    @Path("/sante")
    public Map<String, String> sante() {
        return Collections.singletonMap("statut", "OK");
    }

    private Utilisateur utilisateur() {
        return (Utilisateur) securite.getUserPrincipal();
    }

    /** Renvoie le voyage si l'utilisateur a le droit de le voir. */
    private Voyage autorise(Long id) {
        Voyage v = service.getVoyage(id);
        Utilisateur u = utilisateur();
        if (u.estClient() && !u.getId().equals(v.getClientId())) {
            throw new MetierException(403, "ACCES_REFUSE", "Ce voyage n'est pas le vôtre.", null);
        }
        return v;
    }

    /** L'adresse complète de la ressource créée, pour l'en-tête Location. */
    private URI adresse(String collection, Long id) {
        return uri.getBaseUriBuilder().path(collection + id).build();
    }
}
