package com.info.voyage.partenaire;

import org.codehaus.jackson.JsonNode;

import com.info.voyage.model.TypePrestation;

public class PartenaireVoiture extends Partenaire {

    public PartenaireVoiture() {
        super(TypePrestation.VOITURE, "voitures");
    }

    @Override
    protected void lireOffre(JsonNode json, Offre offre) {
        offre.setNom(json.get("modele").asText());
        offre.setDetail("boîte " + json.path("boite").asText() + ", " + json.get("sieges").asInt() + " places");
        offre.setNiveau(json.get("sieges").asInt() > 5 ? 1 : 0);
        offre.setFamille(json.get("categorie").asText());
    }
}
