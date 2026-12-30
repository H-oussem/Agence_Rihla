package com.info.facturation.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.OneToMany;
import javax.persistence.OrderBy;
import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlTransient;
import javax.xml.bind.annotation.XmlType;

/** Une facture, enregistrée en base et renvoyée telle quelle dans la réponse SOAP. */
@Entity
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "Facture", namespace = "http://service.facturation.info.com/")
public class Facture {

    /** Clé technique, absente du XML. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @XmlTransient
    private Long id;

    /** Donné par le service, par exemple FA-2026-00012. */
    @Column(unique = true, length = 20)
    private String numero;

    /** Référence du voyage. Unique : une seconde demande renvoie la même facture. */
    @Column(nullable = false, unique = true, length = 20)
    private String reference;

    @Column(nullable = false, length = 80)
    private String client;

    @Column(nullable = false, length = 160)
    private String objet;

    /** Date d'émission au format AAAA-MM-JJ. */
    @Column(nullable = false, length = 10)
    private String date;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "facture_id")
    @OrderBy("id")
    private List<LigneFacture> lignes = new ArrayList<>();

    /** Calculé par le service à partir des lignes. */
    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal total;

    /** EMISE ou ANNULEE. Une facture ne se supprime jamais. */
    @Column(nullable = false, length = 10)
    private String statut;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public String getClient() {
        return client;
    }

    public void setClient(String client) {
        this.client = client;
    }

    public String getObjet() {
        return objet;
    }

    public void setObjet(String objet) {
        this.objet = objet;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public List<LigneFacture> getLignes() {
        return lignes;
    }

    public void setLignes(List<LigneFacture> lignes) {
        this.lignes = lignes;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }
}
