package com.info.commun;

import java.security.Principal;

/** La personne (ou le service) qui appelle, lue dans le jeton JWT. */
public class Utilisateur implements Principal {

    /** CLIENT : ses propres voyages. AGENT : le personnel de l'agence. SERVICE : un autre service. */
    public static final String CLIENT = "CLIENT";
    public static final String AGENT = "AGENT";
    public static final String SERVICE = "SERVICE";

    private final Long id;
    private final String email;
    private final String role;

    public Utilisateur(Long id, String email, String role) {
        this.id = id;
        this.email = email;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    @Override
    public String getName() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public boolean estClient() {
        return CLIENT.equals(role);
    }
}
