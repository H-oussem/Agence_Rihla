package com.info.facturation.model;

import java.math.BigDecimal;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlTransient;
import javax.xml.bind.annotation.XmlType;

/** Une ligne : ce qui est vendu et son montant. */
@Entity
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "LigneFacture", namespace = "http://service.facturation.info.com/")
public class LigneFacture {

    /** Clé technique, absente du XML. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @XmlTransient
    private Long id;

    @Column(nullable = false, length = 200)
    private String libelle;

    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal montant;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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
