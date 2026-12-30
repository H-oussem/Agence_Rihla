package com.info.voyage.service;

/** Une étape de la saga a échoué et rien ne peut la remplacer : il faut tout compenser. */
class EchecVoyage extends Exception {

    private static final long serialVersionUID = 1L;

    private final int statutHttp;
    private final String code;

    EchecVoyage(int statutHttp, String code, String message) {
        super(message);
        this.statutHttp = statutHttp;
        this.code = code;
    }

    int getStatutHttp() {
        return statutHttp;
    }

    String getCode() {
        return code;
    }
}
