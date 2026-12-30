package com.info.voyage.partenaire;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.codehaus.jackson.JsonNode;

import com.info.commun.Config;
import com.info.commun.MetierException;
import com.info.voyage.model.TypePrestation;
import com.info.voyage.model.Voyage;

/**
 * Ce que voyage-service attend d'un service partenaire. Les trois services ont les mêmes URI ;
 * seule la lecture de l'offre change, d'où la méthode abstraite lireOffre.
 */
public abstract class Partenaire {

    private final TypePrestation type;
    private final String collection;
    private final AppelRest api;

    protected Partenaire(TypePrestation type, String collection) {
        this.type = type;
        this.collection = "/" + collection;
        this.api = new AppelRest(type.getService(), Config.lire("service." + collection, null));
    }

    public static Partenaire de(TypePrestation type) {
        switch (type) {
            case VOL: return new PartenaireVol();
            case HOTEL: return new PartenaireHotel();
            default: return new PartenaireVoiture();
        }
    }

    /** Traduit le JSON du partenaire dans le vocabulaire de voyage-service. */
    protected abstract void lireOffre(JsonNode json, Offre offre);

    public TypePrestation getType() {
        return type;
    }

    public Offre consulter(Long offreId, Voyage v) {
        return traduire(api.get(collection + "/" + offreId + "?" + criteres(v)));
    }

    /** Les offres encore libres dans la ville du voyage, aux mêmes dates. */
    public List<Offre> chercher(Voyage v) {
        List<Offre> offres = new ArrayList<>();
        for (JsonNode json : api.get(collection + "?ville=" + v.getDestination().replace(" ", "%20") + "&" + criteres(v))) {
            offres.add(traduire(json));
        }
        return offres;
    }

    /** Renvoie l'identifiant de la réservation. */
    public Long reserver(Long offreId, Voyage v) {
        Map<String, Object> demande = new LinkedHashMap<>();
        demande.put("voyageId", v.getId());
        demande.put("debut", v.getDebut());
        demande.put("fin", v.getFin());
        demande.put("voyageurs", v.getVoyageurs());
        return api.post(collection + "/" + offreId + "/reservations", demande).get("id").asLong();
    }

    public void confirmer(Long reservationId) {
        api.put("/reservations/" + reservationId, Collections.singletonMap("statut", "CONFIRMEE"));
    }

    /** Libérer deux fois est sans risque : une réservation qui n'existe plus est déjà libérée. */
    public void liberer(Long reservationId) {
        try {
            api.delete("/reservations/" + reservationId);
        } catch (MetierException e) {
            if (e.getStatut() != 404) {
                throw e;
            }
        }
    }

    private Offre traduire(JsonNode json) {
        Offre offre = new Offre();
        offre.setId(json.get("id").asLong());
        offre.setVille(json.get("ville").asText());
        offre.setMontant(new BigDecimal(json.get("montant").asText()));
        lireOffre(json, offre);
        return offre;
    }

    private static String criteres(Voyage v) {
        return "debut=" + v.getDebut() + "&fin=" + v.getFin() + "&voyageurs=" + v.getVoyageurs();
    }
}
