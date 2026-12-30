package com.info.commun;

import java.security.Principal;

import javax.ws.rs.core.SecurityContext;

import com.sun.jersey.spi.container.ContainerRequest;
import com.sun.jersey.spi.container.ContainerRequestFilter;

/**
 * Passe avant chaque ressource : lit "Authorization: Bearer ..." et dit à Jersey qui appelle.
 * Ensuite, @RolesAllowed sur une méthode du RestRouter décide si ce rôle a le droit d'entrer.
 */
public class FiltreSecurite implements ContainerRequestFilter {

    private static final String PREFIXE = "Bearer ";

    @Override
    public ContainerRequest filter(ContainerRequest requete) {
        String entete = requete.getHeaderValue("Authorization");
        Utilisateur u = entete != null && entete.startsWith(PREFIXE)
                ? Jeton.lire(entete.substring(PREFIXE.length()).trim()) : null;
        boolean https = requete.isSecure();
        requete.setSecurityContext(new SecurityContext() {
            @Override
            public Principal getUserPrincipal() {
                return u;
            }

            @Override
            public boolean isUserInRole(String role) {
                return u != null && u.getRole().equals(role);
            }

            @Override
            public boolean isSecure() {
                return https;
            }

            @Override
            public String getAuthenticationScheme() {
                return "Bearer";
            }
        });
        return requete;
    }
}
