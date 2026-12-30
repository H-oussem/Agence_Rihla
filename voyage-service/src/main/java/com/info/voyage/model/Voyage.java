package com.info.voyage.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

import javax.persistence.CascadeType;
import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.OneToMany;
import javax.persistence.OrderBy;

@Entity
public class Voyage {

    /** A_TRAITER : le voyage est cassé et aucun remplacement n'a été trouvé, un conseiller doit agir. */
    public enum Statut { EN_ATTENTE, CONFIRMEE, ANNULEE, A_TRAITER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String reference;

    // Copie des informations du client au moment de la réservation : les bases sont séparées
    @Column(nullable = false)
    private Long clientId;

    @Column(nullable = false, length = 80)
    private String clientNom;

    @Column(nullable = false, length = 120)
    private String clientEmail;

    @Column(nullable = false, length = 40)
    private String destination;

    @Column(nullable = false)
    private LocalDate debut;

    @Column(nullable = false)
    private LocalDate fin;

    private int voyageurs;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private Statut statut;

    /** Total des offres choisies par le client. */
    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal montantPrevu;

    /** Total réellement débité, remplacements compris. */
    @Column(precision = 10, scale = 3)
    private BigDecimal montantPaye;

    /** Ce que le client accepte de payer en plus si une offre doit être remplacée avant le paiement. */
    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal supplementMax;

    /** Ce que l'agence a payé à la place du client pour réparer le voyage après le paiement. */
    @Column(nullable = false, precision = 10, scale = 3)
    private BigDecimal priseEnCharge = BigDecimal.ZERO;

    /** Identifiant donné par la banque. Le numéro de carte, lui, n'est jamais enregistré. */
    @Column(length = 40)
    private String idTransaction;

    /**
     * Vrai entre la demande de paiement et la réponse de la banque. S'il reste vrai après une panne,
     * le client a peut-être été débité : la compensation doit demander le remboursement.
     */
    @Column(nullable = false)
    private boolean paiementIncertain;

    /** Numéro donné par la facturation, vide tant que la facture n'est pas faite. */
    @Column(length = 20)
    private String numeroFacture;

    @Column(nullable = false)
    private LocalDateTime creeLe;

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "voyage_id")
    @OrderBy("id")
    private Set<Prestation> prestations = new LinkedHashSet<>();

    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "voyage_id")
    @OrderBy("id")
    private Set<Etape> etapes = new LinkedHashSet<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public String getClientNom() {
        return clientNom;
    }

    public void setClientNom(String clientNom) {
        this.clientNom = clientNom;
    }

    public String getClientEmail() {
        return clientEmail;
    }

    public void setClientEmail(String clientEmail) {
        this.clientEmail = clientEmail;
    }

    public String getDestination() {
        return destination;
    }

    public void setDestination(String destination) {
        this.destination = destination;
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

    public Statut getStatut() {
        return statut;
    }

    public void setStatut(Statut statut) {
        this.statut = statut;
    }

    public BigDecimal getMontantPrevu() {
        return montantPrevu;
    }

    public void setMontantPrevu(BigDecimal montantPrevu) {
        this.montantPrevu = montantPrevu;
    }

    public BigDecimal getMontantPaye() {
        return montantPaye;
    }

    public void setMontantPaye(BigDecimal montantPaye) {
        this.montantPaye = montantPaye;
    }

    public BigDecimal getSupplementMax() {
        return supplementMax;
    }

    public void setSupplementMax(BigDecimal supplementMax) {
        this.supplementMax = supplementMax;
    }

    public BigDecimal getPriseEnCharge() {
        return priseEnCharge;
    }

    public void setPriseEnCharge(BigDecimal priseEnCharge) {
        this.priseEnCharge = priseEnCharge;
    }

    public String getIdTransaction() {
        return idTransaction;
    }

    public void setIdTransaction(String idTransaction) {
        this.idTransaction = idTransaction;
    }

    public boolean isPaiementIncertain() {
        return paiementIncertain;
    }

    public void setPaiementIncertain(boolean paiementIncertain) {
        this.paiementIncertain = paiementIncertain;
    }

    public String getNumeroFacture() {
        return numeroFacture;
    }

    public void setNumeroFacture(String numeroFacture) {
        this.numeroFacture = numeroFacture;
    }

    public LocalDateTime getCreeLe() {
        return creeLe;
    }

    public void setCreeLe(LocalDateTime creeLe) {
        this.creeLe = creeLe;
    }

    public Set<Prestation> getPrestations() {
        return prestations;
    }

    public void setPrestations(Set<Prestation> prestations) {
        this.prestations = prestations;
    }

    public Set<Etape> getEtapes() {
        return etapes;
    }

    public void setEtapes(Set<Etape> etapes) {
        this.etapes = etapes;
    }
}
