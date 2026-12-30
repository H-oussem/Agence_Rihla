package com.info.voiture.service;

import java.time.LocalDate;
import java.util.List;

import com.info.voiture.model.DemandeReservation;
import com.info.voiture.model.Voiture;
import com.info.voiture.model.Reservation;

public interface VoitureService {

    List<Voiture> getAllVoitures();

    /** Les offres encore libres dans une ville pour ces dates, avec leur montant total. */
    List<Voiture> rechercher(String ville, LocalDate debut, LocalDate fin, int voyageurs);

    Voiture getVoiture(Long id);

    /** Une offre avec son montant et ce qu'il en reste pour ces dates, même si elle est complète. */
    Voiture estimer(Long id, LocalDate debut, LocalDate fin, int voyageurs);

    Voiture addVoiture(Voiture voiture);

    Voiture updateVoiture(Long id, Voiture voiture);

    void deleteVoiture(Long id);

    Reservation reserver(Long id, DemandeReservation demande);

    Reservation getReservation(Long id);

    Reservation confirmer(Long reservationId);

    void liberer(Long reservationId);
}
