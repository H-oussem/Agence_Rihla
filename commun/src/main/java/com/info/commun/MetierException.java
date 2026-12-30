package com.info.commun;

/** Erreur prévue par le métier. Elle porte le code HTTP que le RestRouter doit renvoyer. */
public class MetierException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int statut;
    private final String code;
    private final String ressource;

    public MetierException(int statut, String code, String message, String ressource) {
        super(message);
        this.statut = statut;
        this.code = code;
        this.ressource = ressource;
    }

    /** 400 : la requête est mal formée, le client doit la corriger. */
    public static MetierException invalide(String message) {
        return new MetierException(400, "REQUETE_INVALIDE", message, null);
    }

    /** 404 : la ressource n'existe pas. */
    public static MetierException introuvable(String message) {
        return new MetierException(404, "INTROUVABLE", message, null);
    }

    /** 409 : la requête est correcte, mais une règle métier la refuse. */
    public static MetierException conflit(String code, String message) {
        return new MetierException(409, code, message, null);
    }

    public int getStatut() {
        return statut;
    }

    public String getCode() {
        return code;
    }

    public String getRessource() {
        return ressource;
    }
}
