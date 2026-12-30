package com.info.voyage.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Corps JSON de POST /api/voyages. */
public class DemandeVoyage {

    private Long clientId;
    private LocalDate debut;
    private LocalDate fin;
    private int voyageurs;
    private Long volId;
    private Long hotelId;
    private Long voitureId;
    private BigDecimal supplementMax;
    private String numeroCarte;

    public Long offreId(TypePrestation type) {
        switch (type) {
            case VOL: return volId;
            case HOTEL: return hotelId;
            default: return voitureId;
        }
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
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

    public Long getVolId() {
        return volId;
    }

    public void setVolId(Long volId) {
        this.volId = volId;
    }

    public Long getHotelId() {
        return hotelId;
    }

    public void setHotelId(Long hotelId) {
        this.hotelId = hotelId;
    }

    public Long getVoitureId() {
        return voitureId;
    }

    public void setVoitureId(Long voitureId) {
        this.voitureId = voitureId;
    }

    public BigDecimal getSupplementMax() {
        return supplementMax;
    }

    public void setSupplementMax(BigDecimal supplementMax) {
        this.supplementMax = supplementMax;
    }

    public String getNumeroCarte() {
        return numeroCarte;
    }

    public void setNumeroCarte(String numeroCarte) {
        this.numeroCarte = numeroCarte;
    }
}
