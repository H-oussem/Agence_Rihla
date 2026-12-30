package com.info.hotel.service;

import java.time.LocalDate;
import java.util.List;

import com.info.hotel.model.DemandeReservation;
import com.info.hotel.model.Hotel;
import com.info.hotel.model.Reservation;

public interface HotelService {

    List<Hotel> getAllHotels();

    /** Les offres encore libres dans une ville pour ces dates, avec leur montant total. */
    List<Hotel> rechercher(String ville, LocalDate debut, LocalDate fin, int voyageurs);

    Hotel getHotel(Long id);

    /** Une offre avec son montant et ce qu'il en reste pour ces dates, même si elle est complète. */
    Hotel estimer(Long id, LocalDate debut, LocalDate fin, int voyageurs);

    Hotel addHotel(Hotel hotel);

    Hotel updateHotel(Long id, Hotel hotel);

    void deleteHotel(Long id);

    Reservation reserver(Long id, DemandeReservation demande);

    Reservation getReservation(Long id);

    Reservation confirmer(Long reservationId);

    void liberer(Long reservationId);
}
