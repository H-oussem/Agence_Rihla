package com.info.notification.model;

import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

/** E-mail simulé : il est enregistré au lieu d'être envoyé. */
@Entity
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String destinataire;

    @Column(nullable = false, length = 160)
    private String sujet;

    @Column(nullable = false, length = 1000)
    private String message;

    /** L'événement qui a déclenché cet e-mail. */
    @Column(nullable = false, length = 40)
    private String evenement;

    @Column(nullable = false)
    private LocalDateTime envoyeeLe;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDestinataire() {
        return destinataire;
    }

    public void setDestinataire(String destinataire) {
        this.destinataire = destinataire;
    }

    public String getSujet() {
        return sujet;
    }

    public void setSujet(String sujet) {
        this.sujet = sujet;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getEvenement() {
        return evenement;
    }

    public void setEvenement(String evenement) {
        this.evenement = evenement;
    }

    public LocalDateTime getEnvoyeeLe() {
        return envoyeeLe;
    }

    public void setEnvoyeeLe(LocalDateTime envoyeeLe) {
        this.envoyeeLe = envoyeeLe;
    }
}
