package com.info.vol.service;

import java.time.LocalDate;
import java.util.List;

import com.info.vol.model.DemandeReservation;
import com.info.vol.model.Vol;
import com.info.vol.model.Reservation;

public interface VolService {

    List<Vol> getAllVols();

    /** Les offres encore libres dans une ville pour ces dates, avec leur montant total. */
    List<Vol> rechercher(String ville, LocalDate debut, LocalDate fin, int voyageurs);

    Vol getVol(Long id);

    /** Une offre avec son montant et ce qu'il en reste pour ces dates, même si elle est complète. */
    Vol estimer(Long id, LocalDate debut, LocalDate fin, int voyageurs);

    Vol addVol(Vol vol);

    Vol updateVol(Long id, Vol vol);

    void deleteVol(Long id);

    Reservation reserver(Long id, DemandeReservation demande);

    Reservation getReservation(Long id);

    Reservation confirmer(Long reservationId);

    void liberer(Long reservationId);
}
