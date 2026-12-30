package com.info.voyage.model;

import java.math.BigDecimal;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

/** Un vol, un hôtel ou une voiture réservés pour un voyage. */
@Entity
public class Prestation {

    public enum Statut { RESERVEE, CONFIRMEE, REMPLACEE, LIBEREE }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TypePrestation type;

    /** Identifiant de l'offre dans le service partenaire. */
    private Long offreId;

    /** Identifiant de la réservation dans le service partenaire. Vide si l'offre était déjà complète. */
    private Long reservationId;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(length = 160)
    private String detail;

    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private Statut statut;

    /** Nom de l'offre que celle-ci remplace, ou rien si c'est le choix du client. */
    @Column(length = 100)
    private String remplace;

    /** Vrai après une réparation, tant que le client peut encore préférer un autre équivalent. */
    private Boolean choixOuvert;

    /** Une prestation active fait partie du voyage actuel. */
    public boolean isActive() {
        return statut == Statut.RESERVEE || statut == Statut.CONFIRMEE;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TypePrestation getType() {
        return type;
    }

    public void setType(TypePrestation type) {
        this.type = type;
    }

    public Long getOffreId() {
        return offreId;
    }

    public void setOffreId(Long offreId) {
        this.offreId = offreId;
    }

    public Long getReservationId() {
        return reservationId;
    }

    public void setReservationId(Long reservationId) {
        this.reservationId = reservationId;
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

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public Statut getStatut() {
        return statut;
    }

    public void setStatut(Statut statut) {
        this.statut = statut;
    }

    public String getRemplace() {
        return remplace;
    }

    public void setRemplace(String remplace) {
        this.remplace = remplace;
    }

    public boolean isChoixOuvert() {
        return Boolean.TRUE.equals(choixOuvert);
    }

    public void setChoixOuvert(boolean choixOuvert) {
        this.choixOuvert = choixOuvert;
    }
}
