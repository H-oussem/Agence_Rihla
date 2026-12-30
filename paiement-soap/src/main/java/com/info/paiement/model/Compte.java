package com.info.paiement.model;

import java.math.BigDecimal;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;

/** Compte bancaire de démonstration. Les numéros de carte sont fictifs. */
@Entity
public class Compte {

    @Id
    @Column(length = 16)
    private String numeroCarte;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal solde;

    public String getNumeroCarte() {
        return numeroCarte;
    }

    public void setNumeroCarte(String numeroCarte) {
        this.numeroCarte = numeroCarte;
    }

    public BigDecimal getSolde() {
        return solde;
    }

    public void setSolde(BigDecimal solde) {
        this.solde = solde;
    }
}
