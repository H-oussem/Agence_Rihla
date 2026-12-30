package com.info.paiement.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.ManyToOne;
import javax.persistence.Table;

@Entity
@Table(name = "operation")
public class Transaction {

    public static final String AUTORISEE = "AUTORISEE";
    public static final String ANNULEE = "ANNULEE";

    @Id
    @Column(length = 40)
    private String idTransaction;

    /** Référence donnée par l'agence. Unique : un même voyage n'est jamais débité deux fois. */
    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @ManyToOne(optional = false)
    private Compte compte;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal montant;

    @Column(nullable = false, length = 20)
    private String statut;

    @Column(nullable = false)
    private LocalDateTime creeLe;

    public String getIdTransaction() {
        return idTransaction;
    }

    public void setIdTransaction(String idTransaction) {
        this.idTransaction = idTransaction;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public Compte getCompte() {
        return compte;
    }

    public void setCompte(Compte compte) {
        this.compte = compte;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public LocalDateTime getCreeLe() {
        return creeLe;
    }

    public void setCreeLe(LocalDateTime creeLe) {
        this.creeLe = creeLe;
    }
}
