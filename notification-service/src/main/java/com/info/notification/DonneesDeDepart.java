package com.info.notification;

import com.info.commun.Demarrage;
import com.info.notification.service.NotificationServiceImpl;

public class DonneesDeDepart extends Demarrage {

    /** Rien à insérer : la lecture suffit pour créer la table au démarrage. */
    @Override
    protected void remplir() {
        new NotificationServiceImpl().getAllNotifications(null);
    }
}
