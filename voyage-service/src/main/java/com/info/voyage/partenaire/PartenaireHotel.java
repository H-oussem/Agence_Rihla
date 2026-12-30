package com.info.voyage.partenaire;

import org.codehaus.jackson.JsonNode;

import com.info.voyage.model.TypePrestation;

public class PartenaireHotel extends Partenaire {

    public PartenaireHotel() {
        super(TypePrestation.HOTEL, "hotels");
    }

    @Override
    protected void lireOffre(JsonNode json, Offre offre) {
        int etoiles = json.get("etoiles").asInt();
        offre.setNom(json.get("nom").asText());
        offre.setDetail(etoiles + " étoiles, " + json.path("quartier").asText());
        offre.setNiveau(etoiles);
        offre.setFamille("hôtel");
    }
}
