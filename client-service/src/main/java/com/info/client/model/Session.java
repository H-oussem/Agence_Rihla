package com.info.client.model;

/** Réponse de POST /api/sessions : le jeton à renvoyer dans "Authorization: Bearer ...". */
public class Session {

    private final String jeton;
    private final Client client;

    public Session(String jeton, Client client) {
        this.jeton = jeton;
        this.client = client;
    }

    public String getJeton() {
        return jeton;
    }

    public Client getClient() {
        return client;
    }
}
