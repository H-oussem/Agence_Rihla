package com.info.voiture;

import java.math.BigDecimal;

import com.info.commun.Demarrage;
import com.info.voiture.model.Voiture;
import com.info.voiture.service.VoitureService;
import com.info.voiture.service.VoitureServiceImpl;

/** Catalogue de départ. Toutes les entreprises sont inventées. */
public class DonneesDeDepart extends Demarrage {

    private final VoitureService service = new VoitureServiceImpl();

    @Override
    protected void remplir() {
        if (!service.getAllVoitures().isEmpty()) {
            return;
        }
        ajouter("Renault Clio", "Citadine", "Istanbul", "Hertz", "manuelle", 5, "95", 8);
        ajouter("Toyota Corolla hybride", "Compacte", "Istanbul", "Hertz", "automatique", 5, "135", 6);
        ajouter("Volkswagen Golf", "Compacte", "Istanbul", "Europcar", "automatique", 5, "140", 5);
        ajouter("Hyundai Tucson", "SUV", "Istanbul", "Europcar", "automatique", 5, "210", 4);
        ajouter("Peugeot 5008", "Familiale", "Istanbul", "Europcar", "manuelle", 7, "245", 3);
        ajouter("Renault Clio", "Citadine", "Rome", "Hertz", "manuelle", 5, "130", 8);
        ajouter("Toyota Corolla hybride", "Compacte", "Rome", "Hertz", "automatique", 5, "180", 6);
        ajouter("Volkswagen Golf", "Compacte", "Rome", "Europcar", "automatique", 5, "190", 5);
        ajouter("Hyundai Tucson", "SUV", "Rome", "Europcar", "automatique", 5, "285", 4);
        ajouter("Peugeot 5008", "Familiale", "Rome", "Europcar", "manuelle", 7, "330", 3);
        ajouter("Renault Clio", "Citadine", "Paris", "Hertz", "manuelle", 5, "140", 8);
        ajouter("Toyota Corolla hybride", "Compacte", "Paris", "Hertz", "automatique", 5, "200", 6);
        ajouter("Volkswagen Golf", "Compacte", "Paris", "Europcar", "automatique", 5, "215", 5);
        ajouter("Hyundai Tucson", "SUV", "Paris", "Europcar", "automatique", 5, "315", 4);
        ajouter("Peugeot 5008", "Familiale", "Paris", "Europcar", "manuelle", 7, "370", 3);
        ajouter("Renault Clio", "Citadine", "Marrakech", "Hertz", "manuelle", 5, "85", 8);
        ajouter("Toyota Corolla hybride", "Compacte", "Marrakech", "Hertz", "automatique", 5, "120", 6);
        ajouter("Volkswagen Golf", "Compacte", "Marrakech", "Europcar", "automatique", 5, "130", 5);
        ajouter("Hyundai Tucson", "SUV", "Marrakech", "Europcar", "automatique", 5, "190", 4);
        ajouter("Peugeot 5008", "Familiale", "Marrakech", "Europcar", "manuelle", 7, "220", 3);
        ajouter("Renault Clio", "Citadine", "Barcelone", "Hertz", "manuelle", 5, "125", 8);
        ajouter("Toyota Corolla hybride", "Compacte", "Barcelone", "Hertz", "automatique", 5, "175", 6);
        ajouter("Volkswagen Golf", "Compacte", "Barcelone", "Europcar", "automatique", 5, "185", 5);
        ajouter("Hyundai Tucson", "SUV", "Barcelone", "Europcar", "automatique", 5, "275", 4);
        ajouter("Peugeot 5008", "Familiale", "Barcelone", "Europcar", "manuelle", 7, "320", 3);
        ajouter("Renault Clio", "Citadine", "Le Caire", "Hertz", "manuelle", 5, "75", 8);
        ajouter("Toyota Corolla hybride", "Compacte", "Le Caire", "Hertz", "automatique", 5, "110", 6);
        ajouter("Volkswagen Golf", "Compacte", "Le Caire", "Europcar", "automatique", 5, "115", 5);
        ajouter("Hyundai Tucson", "SUV", "Le Caire", "Europcar", "automatique", 5, "170", 4);
        ajouter("Peugeot 5008", "Familiale", "Le Caire", "Europcar", "manuelle", 7, "195", 3);
    }

    private void ajouter(String modele, String categorie, String ville, String loueur, String boite, int sieges,
            String prixJour, int quantite) {
        Voiture x = new Voiture();
        x.setModele(modele);
        x.setCategorie(categorie);
        x.setVille(ville);
        x.setLoueur(loueur);
        x.setBoite(boite);
        x.setSieges(sieges);
        x.setPrixJour(new BigDecimal(prixJour));
        x.setQuantite(quantite);
        service.addVoiture(x);
    }
}
