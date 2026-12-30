package com.info.commun;

import java.util.LinkedHashMap;
import java.util.Map;

/** Fait métier publié par un service. Exemple : "VoyageConfirme". */
public class Evenement {

    private String event;
    private Map<String, Object> donnees = new LinkedHashMap<>();

    public Evenement() {
    }

    public Evenement(String event) {
        this.event = event;
    }

    public Evenement avec(String cle, Object valeur) {
        donnees.put(cle, valeur);
        return this;
    }

    public String getEvent() {
        return event;
    }

    public void setEvent(String event) {
        this.event = event;
    }

    public Map<String, Object> getDonnees() {
        return donnees;
    }

    public void setDonnees(Map<String, Object> donnees) {
        this.donnees = donnees;
    }

    /** Lit une donnee sous forme de texte, ou "" si elle est absente. */
    public String texte(String cle) {
        Object valeur = donnees.get(cle);
        return valeur == null ? "" : valeur.toString();
    }
}
