package com.info.notification.resource;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.annotation.security.RolesAllowed;
import javax.ws.rs.Consumes;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.QueryParam;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.SecurityContext;

import com.info.commun.Evenement;
import com.info.commun.Utilisateur;
import com.info.notification.model.Notification;
import com.info.notification.service.NotificationService;
import com.info.notification.service.NotificationServiceImpl;

/** Consommateur d'événements : ce service réagit à ce que voyage-service publie. */
@Path("/")
@Produces(MediaType.APPLICATION_JSON + ";charset=UTF-8")
@Consumes(MediaType.APPLICATION_JSON)
public class RestRouter {

    private final NotificationService service = new NotificationServiceImpl();

    /** 202 Accepted : l'événement est reçu, l'émetteur n'attend pas de résultat. */
    @POST
    @Path("/evenements")
    @RolesAllowed({ Utilisateur.SERVICE, Utilisateur.AGENT })
    public Response recevoir(Evenement evenement) {
        service.traiter(evenement);
        return Response.status(202).build();
    }

    /** Un client ne lit que ses propres messages. Un agent peut tout lire, ou filtrer par destinataire. */
    @GET
    @Path("/notifications")
    @RolesAllowed({ Utilisateur.CLIENT, Utilisateur.AGENT })
    public List<Notification> getAll(@QueryParam("destinataire") String destinataire,
            @Context SecurityContext securite) {
        Utilisateur u = (Utilisateur) securite.getUserPrincipal();
        return service.getAllNotifications(u.estClient() ? u.getName() : destinataire);
    }

    @GET
    @Path("/sante")
    public Map<String, String> sante() {
        return Collections.singletonMap("statut", "OK");
    }
}
