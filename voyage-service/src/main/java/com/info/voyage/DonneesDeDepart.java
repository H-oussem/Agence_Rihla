package com.info.voyage;

import com.info.commun.Demarrage;
import com.info.voyage.service.VoyageService;
import com.info.voyage.service.VoyageServiceImpl;

public class DonneesDeDepart extends Demarrage {

    /** Rien à insérer. La lecture crée les tables, puis on finit ce qu'une panne aurait interrompu. */
    @Override
    protected void remplir() {
        VoyageService service = new VoyageServiceImpl();
        service.getAllVoyages(null);
        service.reprendreApresPanne();
    }
}
