package com.info.voyage.partenaire;

/** Le service appelé ne répond pas, ou répond par une erreur technique. */
public class ServiceIndisponibleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ServiceIndisponibleException(String service) {
        super(service + " ne répond pas.");
    }
}
