package com.info.hotel.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.LockModeType;

import com.info.commun.EditeurEvenements;
import com.info.commun.Evenement;
import com.info.commun.JpaUtil;
import com.info.commun.MetierException;
import com.info.hotel.model.DemandeReservation;
import com.info.hotel.model.Hotel;
import com.info.hotel.model.Reservation;
import com.info.hotel.model.Reservation.Statut;

public class HotelServiceImpl implements HotelService {

    @Override
    public List<Hotel> getAllHotels() {
        return JpaUtil.executer(em -> em.createQuery("select x from Hotel x order by x.id", Hotel.class).getResultList());
    }

    @Override
    public List<Hotel> rechercher(String ville, LocalDate debut, LocalDate fin, int voyageurs) {
        verifierDates(debut, fin, voyageurs);
        return JpaUtil.executer(em -> {
            List<Hotel> libres = new ArrayList<>();
            List<Hotel> offres = em.createQuery(
                    "select x from Hotel x where x.ouvert = true and x.ville = :ville order by x.etoiles desc, x.prixNuit", Hotel.class)
                    .setParameter("ville", ville).getResultList();
            int quantite = (voyageurs + 1) / 2;
            for (Hotel x : offres) {
                int reste = x.getChambres() - occupation(em, x.getId(), debut, fin);
                if (reste >= quantite) {
                    x.setDisponibles(reste);
                    x.setMontant(calculerMontant(x, debut, fin, quantite));
                    libres.add(x);
                }
            }
            return libres;
        });
    }

    @Override
    public Hotel getHotel(Long id) {
        return JpaUtil.executer(em -> trouver(em, id));
    }

    @Override
    public Hotel estimer(Long id, LocalDate debut, LocalDate fin, int voyageurs) {
        verifierDates(debut, fin, voyageurs);
        return JpaUtil.executer(em -> {
            Hotel x = trouver(em, id);
            x.setDisponibles(Math.max(0, x.getChambres() - occupation(em, id, debut, fin)));
            x.setMontant(calculerMontant(x, debut, fin, (voyageurs + 1) / 2));
            return x;
        });
    }

    @Override
    public Hotel addHotel(Hotel hotel) {
        valider(hotel);
        return JpaUtil.executer(em -> {
            hotel.setId(null);
            em.persist(hotel);
            return hotel;
        });
    }

    @Override
    public Hotel updateHotel(Long id, Hotel hotel) {
        valider(hotel);
        boolean[] vientDeFermer = { false };
        Hotel resultat = JpaUtil.executer(em -> {
            Hotel x = trouver(em, id);
            vientDeFermer[0] = x.isOuvert() && !hotel.isOuvert();
            x.setNom(hotel.getNom());
            x.setVille(hotel.getVille());
            x.setQuartier(hotel.getQuartier());
            x.setEtoiles(hotel.getEtoiles());
            x.setPrixNuit(hotel.getPrixNuit());
            x.setChambres(hotel.getChambres());
            x.setAtouts(hotel.getAtouts());
            x.setOuvert(hotel.isOuvert());
            return x;
        });
        if (vientDeFermer[0]) {
            // Les voyages déjà vendus doivent être prévenus : on publie un événement
            EditeurEvenements.publier(new Evenement("OffreFermee").avec("type", "HOTEL").avec("offreId", id));
        }
        return resultat;
    }

    @Override
    public void deleteHotel(Long id) {
        JpaUtil.executer(em -> {
            Hotel x = trouver(em, id);
            long reservations = em.createQuery("select count(r) from Reservation r where r.hotel.id = :id", Long.class)
                    .setParameter("id", id).getSingleResult();
            if (reservations > 0) {
                throw MetierException.conflit("OFFRE_RESERVEE",
                        "Cet hôtel a des réservations. Fermez l'offre au lieu de la supprimer.");
            }
            em.remove(x);
            return null;
        });
    }

    @Override
    public Reservation reserver(Long id, DemandeReservation demande) {
        if (demande == null || demande.getVoyageId() == null) {
            throw MetierException.invalide("Le champ voyageId est obligatoire.");
        }
        LocalDate debut = demande.getDebut();
        LocalDate fin = demande.getFin();
        verifierDates(debut, fin, demande.getVoyageurs());
        return JpaUtil.executer(em -> {
            // Verrou dès la lecture : deux clients ne peuvent pas prendre la dernière place en même temps
            Hotel x = trouver(em, id, LockModeType.PESSIMISTIC_WRITE);

            // Même voyage, même offre : la demande a déjà été traitée, on renvoie la même réservation
            List<Reservation> existantes = em.createQuery(
                    "select r from Reservation r where r.voyageId = :v and r.hotel.id = :id", Reservation.class)
                    .setParameter("v", demande.getVoyageId()).setParameter("id", id).getResultList();
            if (!existantes.isEmpty()) {
                return existantes.get(0);
            }
            if (!x.isOuvert()) {
                throw MetierException.conflit("HOTEL_FERME", "Cet hôtel n'est plus proposé.");
            }
            int quantite = (demande.getVoyageurs() + 1) / 2; // Une chambre pour deux voyageurs
            if (x.getChambres() - occupation(em, id, debut, fin) < quantite) {
                throw MetierException.conflit("HOTEL_COMPLET", "Il ne reste pas assez de chambres à " + x.getNom() + " pour ces dates.");
            }
            Reservation r = new Reservation();
            r.setVoyageId(demande.getVoyageId());
            r.setHotel(x);
            r.setDateDebut(debut);
            r.setDateFin(fin);
            r.setQuantite(quantite);
            r.setMontant(calculerMontant(x, debut, fin, quantite));
            r.setStatut(Statut.EN_ATTENTE);
            r.setCreeLe(LocalDateTime.now());
            em.persist(r);
            return r;
        });
    }

    @Override
    public Reservation getReservation(Long id) {
        return JpaUtil.executer(em -> trouverReservation(em, id));
    }

    @Override
    public Reservation confirmer(Long reservationId) {
        return JpaUtil.executer(em -> {
            Reservation r = trouverReservation(em, reservationId);
            boolean expiree = r.getCreeLe().isBefore(limiteExpiration());
            if (r.getStatut() == Statut.EN_ATTENTE && expiree) {
                throw MetierException.conflit("RESERVATION_EXPIREE", "Cette réservation a expiré.");
            }
            r.setStatut(Statut.CONFIRMEE);
            return r;
        });
    }

    @Override
    public void liberer(Long reservationId) {
        JpaUtil.executer(em -> {
            em.remove(trouverReservation(em, reservationId));
            return null;
        });
    }

    // ---------- Méthodes internes ----------

    private static Hotel trouver(EntityManager em, Long id) {
        return trouver(em, id, LockModeType.NONE);
    }

    private static Hotel trouver(EntityManager em, Long id, LockModeType verrou) {
        Hotel x = em.find(Hotel.class, id, verrou);
        if (x == null) {
            throw MetierException.introuvable("L'hôtel " + id + " n'existe pas.");
        }
        return x;
    }

    private static Reservation trouverReservation(EntityManager em, Long id) {
        Reservation r = em.find(Reservation.class, id);
        if (r == null) {
            throw MetierException.introuvable("La réservation " + id + " n'existe pas.");
        }
        return r;
    }

    /** Une réservation occupe l'hôtel si ses dates chevauchent les dates demandées. */
    private static int occupation(EntityManager em, Long id, LocalDate debut, LocalDate fin) {
        Long total = em.createQuery("select coalesce(sum(r.quantite), 0) from Reservation r"
                + " where r.hotel.id = :id and r.dateDebut < :fin and r.dateFin > :debut"
                + " and (r.statut = :confirmee or r.creeLe > :limite)", Long.class)
                .setParameter("id", id).setParameter("debut", debut).setParameter("fin", fin)
                .setParameter("confirmee", Statut.CONFIRMEE).setParameter("limite", limiteExpiration())
                .getSingleResult();
        return total.intValue();
    }

    private static LocalDateTime limiteExpiration() {
        return LocalDateTime.now().minusMinutes(Reservation.EXPIRATION_MINUTES);
    }

    private static BigDecimal calculerMontant(Hotel h, LocalDate debut, LocalDate fin, int quantite) {
        long nuits = ChronoUnit.DAYS.between(debut, fin);
        return h.getPrixNuit().multiply(BigDecimal.valueOf(nuits * quantite));
    }

    private static void verifierDates(LocalDate debut, LocalDate fin, int voyageurs) {
        if (debut == null || fin == null || !fin.isAfter(debut)) {
            throw MetierException.invalide("La date de fin doit être après la date de début.");
        }
        if (debut.isBefore(LocalDate.now())) {
            throw MetierException.invalide("La date de début est déjà passée.");
        }
        if (voyageurs < 1 || voyageurs > 9) {
            throw MetierException.invalide("Le nombre de voyageurs doit être entre 1 et 9.");
        }
    }

    private static void valider(Hotel x) {
        if (x == null) {
            throw MetierException.invalide("Le corps de la requête est vide.");
        }
        if (vide(x.getNom()) || vide(x.getVille())) {
            throw MetierException.invalide("Le nom et la ville sont obligatoires.");
        }
        if (x.getEtoiles() < 1 || x.getEtoiles() > 5) {
            throw MetierException.invalide("Le nombre d'étoiles doit être entre 1 et 5.");
        }
        if (x.getPrixNuit() == null || x.getPrixNuit().signum() <= 0 || x.getChambres() < 0) {
            throw MetierException.invalide("Le prix doit être positif et le nombre de chambres ne peut pas être négatif.");
        }
    }

    private static boolean vide(String s) {
        return s == null || s.trim().isEmpty();
    }
}
