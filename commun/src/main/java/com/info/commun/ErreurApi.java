package com.info.commun;

/** Corps JSON de toutes les erreurs : le code HTTP dit quoi, ce corps dit pourquoi. */
public class ErreurApi {

    private String code;
    private String message;
    /** URI de la ressource concernée, quand il y en a une (ex. : le voyage annulé). */
    private String ressource;

    public ErreurApi() {
    }

    public ErreurApi(String code, String message, String ressource) {
        this.code = code;
        this.message = message;
        this.ressource = ressource;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getRessource() {
        return ressource;
    }

    public void setRessource(String ressource) {
        this.ressource = ressource;
    }
}
