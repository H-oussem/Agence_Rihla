package com.info.hotel;

import java.math.BigDecimal;

import com.info.commun.Demarrage;
import com.info.hotel.model.Hotel;
import com.info.hotel.service.HotelService;
import com.info.hotel.service.HotelServiceImpl;

/** Catalogue de départ. Toutes les entreprises sont inventées. */
public class DonneesDeDepart extends Demarrage {

    private final HotelService service = new HotelServiceImpl();

    @Override
    protected void remplir() {
        if (!service.getAllHotels().isEmpty()) {
            return;
        }
        ajouter("Çırağan Palace Kempinski", "Istanbul", "Beşiktaş", 5, "410", 12, "Vue sur le Bosphore, hammam");
        ajouter("Mercure Taksim", "Istanbul", "Taksim", 4, "265", 18, "Petit-déjeuner, terrasse");
        ajouter("Hilton Garden Inn", "Istanbul", "Corne d'Or", 4, "248", 20, "Petit-déjeuner, jardin");
        ajouter("Novotel Bosphorus", "Istanbul", "Karaköy", 4, "292", 14, "Salle de sport, terrasse");
        ajouter("Ibis Zeytinburnu", "Istanbul", "Zeytinburnu", 3, "165", 16, "Près du tramway");
        ajouter("Hassler Roma", "Rome", "Place d'Espagne", 5, "520", 10, "Terrasse, spa");
        ajouter("Mercure Colosseo", "Rome", "Colisée", 4, "338", 15, "Petit-déjeuner, terrasse");
        ajouter("Radisson Blu GHR", "Rome", "Parioli", 4, "315", 12, "Petit-déjeuner, jardin");
        ajouter("NH Collection Veneto", "Rome", "Via Veneto", 4, "362", 9, "Petit-déjeuner");
        ajouter("Ibis Styles Eur", "Rome", "EUR", 3, "205", 24, "Près du métro");
        ajouter("Ritz Paris", "Paris", "place Vendôme", 5, "690", 8, "Spa, conciergerie");
        ajouter("Novotel Les Halles", "Paris", "1er arrondissement", 4, "420", 14, "Petit-déjeuner, bar");
        ajouter("Mercure Montmartre", "Paris", "18e arrondissement", 4, "398", 16, "Petit-déjeuner, bar");
        ajouter("Pullman Tour Eiffel", "Paris", "15e arrondissement", 4, "455", 11, "Vue sur la tour Eiffel");
        ajouter("Ibis Gare de Lyon", "Paris", "12e arrondissement", 3, "260", 30, "Près de la gare");
        ajouter("La Mamounia", "Marrakech", "Médina", 5, "430", 10, "Jardins, piscine, hammam");
        ajouter("Radisson Blu Carré Eden", "Marrakech", "Guéliz", 4, "240", 8, "Piscine, petit-déjeuner");
        ajouter("Club Med La Palmeraie", "Marrakech", "Palmeraie", 4, "225", 9, "Piscine, petit-déjeuner");
        ajouter("Novotel Marrakech", "Marrakech", "Hivernage", 4, "268", 14, "Piscine, jardin");
        ajouter("Ibis Centre Gare", "Marrakech", "Guéliz", 3, "145", 12, "Près de la gare");
        ajouter("W Barcelona", "Barcelone", "Barceloneta", 5, "560", 9, "Vue sur la mer, piscine");
        ajouter("H10 Port Vell", "Barcelone", "Port Vell", 4, "372", 13, "Petit-déjeuner, terrasse");
        ajouter("Novotel Barcelona City", "Barcelone", "Poblenou", 4, "345", 12, "Piscine sur le toit");
        ajouter("Hilton Diagonal Mar", "Barcelone", "Diagonal Mar", 4, "398", 15, "Près de la plage, piscine");
        ajouter("Ibis Glòries", "Barcelone", "Glòries", 3, "218", 22, "Près du métro");
        ajouter("Four Seasons Nile Plaza", "Le Caire", "Garden City", 5, "360", 12, "Vue sur le Nil, piscine");
        ajouter("Novotel El Borg", "Le Caire", "Gezira", 4, "198", 14, "Petit-déjeuner, vue sur le Nil");
        ajouter("Hilton Zamalek", "Le Caire", "Zamalek", 4, "215", 16, "Petit-déjeuner, piscine");
        ajouter("Mercure Le Sphinx", "Le Caire", "Gizeh", 4, "232", 18, "Vue sur les pyramides");
        ajouter("Victoria Hotel", "Le Caire", "Centre-ville", 3, "110", 20, "Petit-déjeuner");
    }

    private void ajouter(String nom, String ville, String quartier, int etoiles, String prixNuit, int chambres,
            String atouts) {
        Hotel x = new Hotel();
        x.setNom(nom);
        x.setVille(ville);
        x.setQuartier(quartier);
        x.setEtoiles(etoiles);
        x.setPrixNuit(new BigDecimal(prixNuit));
        x.setChambres(chambres);
        x.setAtouts(atouts);
        service.addHotel(x);
    }
}
