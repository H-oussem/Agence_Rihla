package com.info.notification.service;

import java.util.List;

import com.info.commun.Evenement;
import com.info.notification.model.Notification;

public interface NotificationService {

    /** Traite un événement reçu. Renvoie null si ce service n'est pas concerné. */
    Notification traiter(Evenement evenement);

    List<Notification> getAllNotifications(String destinataire);
}
