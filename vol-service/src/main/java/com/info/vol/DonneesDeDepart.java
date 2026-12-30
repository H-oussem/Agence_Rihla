package com.info.vol;

import java.math.BigDecimal;

import com.info.commun.Demarrage;
import com.info.vol.model.Vol;
import com.info.vol.service.VolService;
import com.info.vol.service.VolServiceImpl;

/** Catalogue de départ. Toutes les entreprises sont inventées. */
public class DonneesDeDepart extends Demarrage {

    private final VolService service = new VolServiceImpl();

    @Override
    protected void remplir() {
        if (!service.getAllVols().isEmpty()) {
            return;
        }
        ajouter("TK 214", "Turkish Airlines", "Istanbul", "07:40", "11:15", "19:30", 0, "780", 24);
        ajouter("TU 118", "Tunisair", "Istanbul", "13:20", "16:55", "21:05", 0, "715", 30);
        ajouter("BJ 502", "Nouvelair", "Istanbul", "10:05", "16:40", "12:10", 1, "598", 40);
        ajouter("AZ 330", "ITA Airways", "Rome", "08:10", "09:35", "20:15", 0, "520", 24);
        ajouter("TU 141", "Tunisair", "Rome", "14:45", "16:10", "18:20", 0, "476", 30);
        ajouter("BJ 611", "Nouvelair", "Rome", "18:30", "19:55", "11:00", 0, "438", 36);
        ajouter("AF 402", "Air France", "Paris", "07:15", "09:45", "19:50", 0, "690", 28);
        ajouter("TU 176", "Tunisair", "Paris", "12:30", "15:00", "20:40", 0, "642", 34);
        ajouter("BJ 720", "Nouvelair", "Paris", "06:20", "11:35", "17:15", 1, "545", 40);
        ajouter("AT 518", "Royal Air Maroc", "Marrakech", "09:25", "11:20", "18:40", 0, "610", 22);
        ajouter("TU 203", "Tunisair", "Marrakech", "15:10", "17:05", "20:30", 0, "572", 26);
        ajouter("BJ 833", "Nouvelair", "Marrakech", "07:50", "12:45", "13:35", 1, "490", 36);
        ajouter("VY 640", "Vueling", "Barcelone", "08:35", "10:30", "19:10", 0, "585", 24);
        ajouter("TU 229", "Tunisair", "Barcelone", "13:55", "15:50", "21:20", 0, "548", 30);
        ajouter("BJ 905", "Nouvelair", "Barcelone", "17:05", "19:00", "10:25", 0, "499", 36);
        ajouter("MS 755", "EgyptAir", "Le Caire", "10:20", "14:20", "16:05", 0, "820", 24);
        ajouter("TU 254", "Tunisair", "Le Caire", "16:40", "20:40", "09:15", 0, "768", 28);
        ajouter("BJ 948", "Nouvelair", "Le Caire", "06:55", "14:10", "15:20", 1, "655", 40);
    }

    private void ajouter(String numero, String compagnie, String ville, String heureDepart, String heureArrivee,
            String heureRetour, int escales, String prix, int places) {
        Vol x = new Vol();
        x.setNumero(numero);
        x.setCompagnie(compagnie);
        x.setDepart("Tunis");
        x.setVille(ville);
        x.setHeureDepart(heureDepart);
        x.setHeureArrivee(heureArrivee);
        x.setHeureRetour(heureRetour);
        x.setEscales(escales);
        x.setPrix(new BigDecimal(prix));
        x.setPlaces(places);
        service.addVol(x);
    }
}
