package com.info.voiture.service;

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
import com.info.voiture.model.DemandeReservation;
import com.info.voiture.model.Voiture;
import com.info.voiture.model.Reservation;
import com.info.voiture.model.Reservation.Statut;

public class VoitureServiceImpl implements VoitureService {

    @Override
    public List<Voiture> getAllVoitures() {
        return JpaUtil.executer(em -> em.createQuery("select x from Voiture x order by x.id", Voiture.class).getResultList());
    }

    @Override
    public List<Voiture> rechercher(String ville, LocalDate debut, LocalDate fin, int voyageurs) {
        verifierDates(debut, fin, voyageurs);
        return JpaUtil.executer(em -> {
            List<Voiture> libres = new ArrayList<>();
            List<Voiture> offres = em.createQuery(
                    "select x from Voiture x where x.ouvert = true and x.ville = :ville order by x.prixJour", Voiture.class)
                    .setParameter("ville", ville).getResultList();
            int quantite = 1;
            for (Voiture x : offres) {
                int reste = x.getQuantite() - occupation(em, x.getId(), debut, fin);
                if (reste >= quantite && x.getSieges() >= voyageurs) {
                    x.setDisponibles(reste);
                    x.setMontant(calculerMontant(x, debut, fin, quantite));
                    libres.add(x);
                }
            }
            return libres;
        });
    }

    @Override
    public Voiture getVoiture(Long id) {
        return JpaUtil.executer(em -> trouver(em, id));
    }

    @Override
    public Voiture estimer(Long id, LocalDate debut, LocalDate fin, int voyageurs) {
        verifierDates(debut, fin, voyageurs);
        return JpaUtil.executer(em -> {
            Voiture x = trouver(em, id);
            x.setDisponibles(Math.max(0, x.getQuantite() - occupation(em, id, debut, fin)));
            x.setMontant(calculerMontant(x, debut, fin, 1));
            return x;
        });
    }

    @Override
    public Voiture addVoiture(Voiture voiture) {
        valider(voiture);
        return JpaUtil.executer(em -> {
            voiture.setId(null);
            em.persist(voiture);
            return voiture;
        });
    }

    @Override
    public Voiture updateVoiture(Long id, Voiture voiture) {
        valider(voiture);
        boolean[] vientDeFermer = { false };
        Voiture resultat = JpaUtil.executer(em -> {
            Voiture x = trouver(em, id);
            vientDeFermer[0] = x.isOuvert() && !voiture.isOuvert();
            x.setModele(voiture.getModele());
            x.setCategorie(voiture.getCategorie());
            x.setVille(voiture.getVille());
            x.setLoueur(voiture.getLoueur());
            x.setBoite(voiture.getBoite());
            x.setSieges(voiture.getSieges());
            x.setPrixJour(voiture.getPrixJour());
            x.setQuantite(voiture.getQuantite());
            x.setOuvert(voiture.isOuvert());
            return x;
        });
        if (vientDeFermer[0]) {
            // Les voyages déjà vendus doivent être prévenus : on publie un événement
            EditeurEvenements.publier(new Evenement("OffreFermee").avec("type", "VOITURE").avec("offreId", id));
        }
        return resultat;
    }

    @Override
    public void deleteVoiture(Long id) {
        JpaUtil.executer(em -> {
            Voiture x = trouver(em, id);
            long reservations = em.createQuery("select count(r) from Reservation r where r.voiture.id = :id", Long.class)
                    .setParameter("id", id).getSingleResult();
            if (reservations > 0) {
                throw MetierException.conflit("OFFRE_RESERVEE",
                        "Cette voiture a des réservations. Fermez l'offre au lieu de la supprimer.");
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
            Voiture x = trouver(em, id, LockModeType.PESSIMISTIC_WRITE);

            // Même voyage, même offre : la demande a déjà été traitée, on renvoie la même réservation
            List<Reservation> existantes = em.createQuery(
                    "select r from Reservation r where r.voyageId = :v and r.voiture.id = :id", Reservation.class)
                    .setParameter("v", demande.getVoyageId()).setParameter("id", id).getResultList();
            if (!existantes.isEmpty()) {
                return existantes.get(0);
            }
            if (!x.isOuvert()) {
                throw MetierException.conflit("VOITURE_RETIREE", "Cette voiture n'est plus proposée.");
            }
            int quantite = 1; // Une seule voiture par voyage
            if (x.getQuantite() - occupation(em, id, debut, fin) < quantite) {
                throw MetierException.conflit("VOITURE_INDISPONIBLE", x.getModele() + " n'est plus disponible à ces dates.");
            }
            if (x.getSieges() < demande.getVoyageurs()) {
                throw MetierException.conflit("VOITURE_TROP_PETITE", x.getModele() + " n'a pas assez de sièges.");
            }
            Reservation r = new Reservation();
            r.setVoyageId(demande.getVoyageId());
            r.setVoiture(x);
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

    private static Voiture trouver(EntityManager em, Long id) {
        return trouver(em, id, LockModeType.NONE);
    }

    private static Voiture trouver(EntityManager em, Long id, LockModeType verrou) {
        Voiture x = em.find(Voiture.class, id, verrou);
        if (x == null) {
            throw MetierException.introuvable("La voiture " + id + " n'existe pas.");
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

    /** Une voiture est prise si ses dates chevauchent les dates demandées. */
    private static int occupation(EntityManager em, Long id, LocalDate debut, LocalDate fin) {
        Long total = em.createQuery("select coalesce(sum(r.quantite), 0) from Reservation r"
                + " where r.voiture.id = :id and r.dateDebut < :fin and r.dateFin > :debut"
                + " and (r.statut = :confirmee or r.creeLe > :limite)", Long.class)
                .setParameter("id", id).setParameter("debut", debut).setParameter("fin", fin)
                .setParameter("confirmee", Statut.CONFIRMEE).setParameter("limite", limiteExpiration())
                .getSingleResult();
        return total.intValue();
    }

    private static LocalDateTime limiteExpiration() {
        return LocalDateTime.now().minusMinutes(Reservation.EXPIRATION_MINUTES);
    }

    private static BigDecimal calculerMontant(Voiture v, LocalDate debut, LocalDate fin, int quantite) {
        long jours = ChronoUnit.DAYS.between(debut, fin);
        return v.getPrixJour().multiply(BigDecimal.valueOf(jours * quantite));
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

    private static void valider(Voiture x) {
        if (x == null) {
            throw MetierException.invalide("Le corps de la requête est vide.");
        }
        if (vide(x.getModele()) || vide(x.getCategorie()) || vide(x.getVille())) {
            throw MetierException.invalide("Le modèle, la catégorie et la ville sont obligatoires.");
        }
        if (x.getPrixJour() == null || x.getPrixJour().signum() <= 0 || x.getSieges() < 1 || x.getQuantite() < 0) {
            throw MetierException.invalide("Le prix et les sièges doivent être positifs, la quantité ne peut pas être négative.");
        }
    }

    private static boolean vide(String s) {
        return s == null || s.trim().isEmpty();
    }
}
