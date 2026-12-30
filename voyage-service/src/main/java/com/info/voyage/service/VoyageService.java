package com.info.voyage.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.info.commun.Evenement;
import com.info.voyage.facturation.Facture;
import com.info.voyage.model.DemandeVoyage;
import com.info.voyage.model.Voyage;
import com.info.voyage.partenaire.Offre;

public interface VoyageService {

    /** Tous les voyages, ou ceux d'un client. */
    List<Voyage> getAllVoyages(Long clientId);

    Voyage getVoyage(Long id);

    /** Réserve le vol, l'hôtel et la voiture, paie, puis confirme. */
    Voyage addVoyage(DemandeVoyage demande);

    /** Annule le voyage : remboursement et libération des trois réservations. */
    void deleteVoyage(Long id);

    /** La facture émise par le service SOAP. */
    Facture getFacture(Long id);

    /** Un agent émet la facture qui avait échoué. */
    Facture addFacture(Long id);

    /** Un agent relance la réparation d'un voyage A_TRAITER, avec le supplément que l'agence accepte. */
    Voyage reparer(Long id, BigDecimal supplementMax);

    /** Après une réparation : l'offre gardée, puis les autres équivalents que le client peut préférer. */
    List<Offre> getEquivalents(Long id, Long prestationId);

    /** Le client garde le remplacement ou en choisit un autre. L'agence paie la différence. */
    Voyage choisir(Long id, Long prestationId, Long offreId);

    /** Défait les réservations interrompues par un arrêt du service. */
    void reprendreApresPanne();

    /** Réagit à un événement publié par un service partenaire. */
    void traiter(Evenement evenement);

    /** L'état de chaque service : true s'il répond. */
    Map<String, Boolean> etatDesServices();
}
