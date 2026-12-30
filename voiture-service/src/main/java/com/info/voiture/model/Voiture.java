package com.info.voiture.model;

import java.math.BigDecimal;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Transient;

@Entity
public class Voiture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String modele;

    @Column(nullable = false, length = 30)
    private String categorie;

    @Column(nullable = false, length = 40)
    private String ville;

    @Column(nullable = false, length = 60)
    private String loueur;

    @Column(nullable = false, length = 20)
    private String boite;

    private int sieges;

    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal prixJour;

    /** Nombre de voitures identiques dans l'agence. */
    private int quantite;

    /** Une offre fermée n'est plus proposée et ne peut plus être réservée. */
    private boolean ouvert = true;

    // Calculés pour les dates demandées, jamais enregistrés dans la base
    @Transient
    private Integer disponibles;

    @Transient
    private BigDecimal montant;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getModele() {
        return modele;
    }

    public void setModele(String modele) {
        this.modele = modele;
    }

    public String getCategorie() {
        return categorie;
    }

    public void setCategorie(String categorie) {
        this.categorie = categorie;
    }

    public String getVille() {
        return ville;
    }

    public void setVille(String ville) {
        this.ville = ville;
    }

    public String getLoueur() {
        return loueur;
    }

    public void setLoueur(String loueur) {
        this.loueur = loueur;
    }

    public String getBoite() {
        return boite;
    }

    public void setBoite(String boite) {
        this.boite = boite;
    }

    public int getSieges() {
        return sieges;
    }

    public void setSieges(int sieges) {
        this.sieges = sieges;
    }

    public BigDecimal getPrixJour() {
        return prixJour;
    }

    public void setPrixJour(BigDecimal prixJour) {
        this.prixJour = prixJour;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public boolean isOuvert() {
        return ouvert;
    }

    public void setOuvert(boolean ouvert) {
        this.ouvert = ouvert;
    }

    public Integer getDisponibles() {
        return disponibles;
    }

    public void setDisponibles(Integer disponibles) {
        this.disponibles = disponibles;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }
}
