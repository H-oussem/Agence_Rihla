package com.info.voyage.partenaire;

import java.math.BigDecimal;

/**
 * Une offre vue par voyage-service. Vol, hôtel et voiture ont chacun leur vocabulaire ;
 * ici on ne garde que ce qui sert à les réserver et à les comparer.
 */
public class Offre {

    private Long id;
    private String nom;
    private String detail;
    private String ville;
    /** Plus il est grand, mieux c'est : étoiles, vol direct, grande voiture. */
    private int niveau;
    /** Ce qui rend deux offres semblables : matin ou après-midi, catégorie de voiture. */
    private String famille;
    private BigDecimal montant;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public String getVille() {
        return ville;
    }

    public void setVille(String ville) {
        this.ville = ville;
    }

    public int getNiveau() {
        return niveau;
    }

    public void setNiveau(int niveau) {
        this.niveau = niveau;
    }

    public String getFamille() {
        return famille;
    }

    public void setFamille(String famille) {
        this.famille = famille;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }
}
