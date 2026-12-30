package com.info.voyage.partenaire;

import org.codehaus.jackson.JsonNode;

import com.info.voyage.model.TypePrestation;

public class PartenaireVol extends Partenaire {

    public PartenaireVol() {
        super(TypePrestation.VOL, "vols");
    }

    @Override
    protected void lireOffre(JsonNode json, Offre offre) {
        int escales = json.get("escales").asInt();
        String depart = json.get("heureDepart").asText();
        offre.setNom(json.get("compagnie").asText() + " " + json.get("numero").asText());
        offre.setDetail("départ " + depart + ", " + (escales == 0 ? "direct" : escales + " escale"));
        offre.setNiveau(-escales);
        offre.setFamille(depart.compareTo("12:00") < 0 ? "matin" : "après-midi");
    }
}
