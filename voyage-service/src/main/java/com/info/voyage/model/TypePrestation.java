package com.info.voyage.model;

/** Les trois éléments d'un voyage, dans l'ordre où ils sont réservés. */
public enum TypePrestation {
    VOL("vol-service"), HOTEL("hotel-service"), VOITURE("voiture-service");

    private final String service;

    TypePrestation(String service) {
        this.service = service;
    }

    public String getService() {
        return service;
    }
}
