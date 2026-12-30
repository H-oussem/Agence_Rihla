package com.info.voyage.facturation;

import java.math.BigDecimal;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlType;

/** Copie côté client du type LigneFacture décrit dans le WSDL. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "LigneFacture", namespace = "http://service.facturation.info.com/")
public class LigneFacture {

    private String libelle;
    private BigDecimal montant;

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }
}
