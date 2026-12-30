package com.info.voiture.model;

import java.time.LocalDate;

/** Corps JSON envoyé pour réserver. Le montant n'y figure pas : c'est le serveur qui le calcule. */
public class DemandeReservation {

    private Long voyageId;
    private LocalDate debut;
    private LocalDate fin;
    private int voyageurs;

    public Long getVoyageId() {
        return voyageId;
    }

    public void setVoyageId(Long voyageId) {
        this.voyageId = voyageId;
    }

    public LocalDate getDebut() {
        return debut;
    }

    public void setDebut(LocalDate debut) {
        this.debut = debut;
    }

    public LocalDate getFin() {
        return fin;
    }

    public void setFin(LocalDate fin) {
        this.fin = fin;
    }

    public int getVoyageurs() {
        return voyageurs;
    }

    public void setVoyageurs(int voyageurs) {
        this.voyageurs = voyageurs;
    }
}
