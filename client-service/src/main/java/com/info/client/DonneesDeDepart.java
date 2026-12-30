package com.info.client;

import com.info.client.model.Inscription;
import com.info.client.service.ClientService;
import com.info.client.service.ClientServiceImpl;
import com.info.commun.Demarrage;
import com.info.commun.Utilisateur;

/** Deux comptes de démonstration : une cliente et un agent de l'agence. */
public class DonneesDeDepart extends Demarrage {

    private final ClientService service = new ClientServiceImpl();

    @Override
    protected void remplir() {
        creer("Amira Ben Salah", "amira@exemple.tn", "20 000 000", "amira2026", Utilisateur.CLIENT);
        creer("Karim, agent Rihla", "agent@exemple.tn", "70 000 000", "agent2026", Utilisateur.AGENT);
    }

    private void creer(String nom, String email, String telephone, String motDePasse, String role) {
        if (service.getClientsByEmail(email).isEmpty()) {
            Inscription i = new Inscription();
            i.setNom(nom);
            i.setEmail(email);
            i.setTelephone(telephone);
            i.setMotDePasse(motDePasse);
            service.addClient(i, role);
        }
    }
}
