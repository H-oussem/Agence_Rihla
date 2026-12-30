package com.info.notification.service;

import java.time.LocalDateTime;
import java.util.List;

import com.info.commun.Evenement;
import com.info.commun.JpaUtil;
import com.info.commun.MetierException;
import com.info.notification.model.Notification;

public class NotificationServiceImpl implements NotificationService {

    @Override
    public Notification traiter(Evenement e) {
        if (e == null || e.getEvent() == null) {
            throw MetierException.invalide("Le champ event est obligatoire.");
        }
        String ref = e.texte("reference");
        String ville = e.texte("destination");
        switch (e.getEvent()) {
            case "VoyageConfirme":
                return envoyer(e, "Votre voyage à " + ville + " est confirmé (" + ref + ")",
                        "Bonjour " + e.texte("clientNom") + ",\nVol, hôtel et voiture sont réservés. Montant payé : "
                                + e.texte("montant") + " DT.");
            case "VoyageRepare":
                return envoyer(e, "Votre voyage à " + ville + " a changé, tout est réglé (" + ref + ")",
                        "Bonjour " + e.texte("clientNom") + ",\n" + e.texte("ancien") + " n'est plus disponible. "
                                + "Nous avons réservé " + e.texte("nouveau") + ". Vous n'avez rien à payer en plus.");
            case "VoyageModifie":
                return envoyer(e, "Votre choix pour " + ville + " est enregistré (" + ref + ")",
                        "Bonjour " + e.texte("clientNom") + ",\n" + e.texte("nouveau") + " est réservé à la place de "
                                + e.texte("ancien") + ". Vous n'avez rien à payer en plus.");
            case "VoyageAnnule":
                return envoyer(e, "Votre voyage à " + ville + " est annulé (" + ref + ")",
                        "Bonjour " + e.texte("clientNom") + ",\n" + e.texte("motif"));
            case "VoyageATraiter":
                return envoyer(e, "Un conseiller s'occupe de votre voyage à " + ville + " (" + ref + ")",
                        "Bonjour " + e.texte("clientNom") + ",\n" + e.texte("ancien")
                                + " n'est plus disponible et aucun équivalent n'est libre. Nous vous appelons.");
            default:
                return null;
        }
    }

    private static Notification envoyer(Evenement e, String sujet, String message) {
        if (e.texte("clientEmail").isEmpty()) {
            throw MetierException.invalide("La donnée clientEmail est obligatoire.");
        }
        Notification n = new Notification();
        n.setDestinataire(e.texte("clientEmail"));
        n.setSujet(sujet);
        n.setMessage(message);
        n.setEvenement(e.getEvent());
        n.setEnvoyeeLe(LocalDateTime.now());
        return JpaUtil.executer(em -> {
            em.persist(n);
            return n;
        });
    }

    @Override
    public List<Notification> getAllNotifications(String destinataire) {
        return JpaUtil.executer(em -> em.createQuery("select n from Notification n"
                + " where :d is null or n.destinataire = :d order by n.id desc", Notification.class)
                .setParameter("d", destinataire).setMaxResults(100).getResultList());
    }
}
