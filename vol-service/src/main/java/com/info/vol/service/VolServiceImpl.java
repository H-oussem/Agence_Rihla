package com.info.vol.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.persistence.EntityManager;
import javax.persistence.LockModeType;

import com.info.commun.EditeurEvenements;
import com.info.commun.Evenement;
import com.info.commun.JpaUtil;
import com.info.commun.MetierException;
import com.info.vol.model.DemandeReservation;
import com.info.vol.model.Vol;
import com.info.vol.model.Reservation;
import com.info.vol.model.Reservation.Statut;

public class VolServiceImpl implements VolService {

    @Override
    public List<Vol> getAllVols() {
        return JpaUtil.executer(em -> em.createQuery("select x from Vol x order by x.id", Vol.class).getResultList());
    }

    @Override
    public List<Vol> rechercher(String ville, LocalDate debut, LocalDate fin, int voyageurs) {
        verifierDates(debut, fin, voyageurs);
        return JpaUtil.executer(em -> {
            List<Vol> libres = new ArrayList<>();
            List<Vol> offres = em.createQuery(
                    "select x from Vol x where x.ouvert = true and x.ville = :ville order by x.prix", Vol.class)
                    .setParameter("ville", ville).getResultList();
            int quantite = voyageurs;
            for (Vol x : offres) {
                int reste = x.getPlaces() - occupation(em, x.getId(), debut, fin);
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
    public Vol getVol(Long id) {
        return JpaUtil.executer(em -> trouver(em, id));
    }

    @Override
    public Vol estimer(Long id, LocalDate debut, LocalDate fin, int voyageurs) {
        verifierDates(debut, fin, voyageurs);
        return JpaUtil.executer(em -> {
            Vol x = trouver(em, id);
            x.setDisponibles(Math.max(0, x.getPlaces() - occupation(em, id, debut, fin)));
            x.setMontant(calculerMontant(x, debut, fin, voyageurs));
            return x;
        });
    }

    @Override
    public Vol addVol(Vol vol) {
        valider(vol);
        return JpaUtil.executer(em -> {
            vol.setId(null);
            em.persist(vol);
            return vol;
        });
    }

    @Override
    public Vol updateVol(Long id, Vol vol) {
        valider(vol);
        boolean[] vientDeFermer = { false };
        Vol resultat = JpaUtil.executer(em -> {
            Vol x = trouver(em, id);
            vientDeFermer[0] = x.isOuvert() && !vol.isOuvert();
            x.setNumero(vol.getNumero());
            x.setCompagnie(vol.getCompagnie());
            x.setDepart(vol.getDepart());
            x.setVille(vol.getVille());
            x.setHeureDepart(vol.getHeureDepart());
            x.setHeureArrivee(vol.getHeureArrivee());
            x.setHeureRetour(vol.getHeureRetour());
            x.setEscales(vol.getEscales());
            x.setPrix(vol.getPrix());
            x.setPlaces(vol.getPlaces());
            x.setOuvert(vol.isOuvert());
            return x;
        });
        if (vientDeFermer[0]) {
            // Les voyages déjà vendus doivent être prévenus : on publie un événement
            EditeurEvenements.publier(new Evenement("OffreFermee").avec("type", "VOL").avec("offreId", id));
        }
        return resultat;
    }

    @Override
    public void deleteVol(Long id) {
        JpaUtil.executer(em -> {
            Vol x = trouver(em, id);
            long reservations = em.createQuery("select count(r) from Reservation r where r.vol.id = :id", Long.class)
                    .setParameter("id", id).getSingleResult();
            if (reservations > 0) {
                throw MetierException.conflit("OFFRE_RESERVEE",
                        "Ce vol a des réservations. Fermez l'offre au lieu de la supprimer.");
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
            Vol x = trouver(em, id, LockModeType.PESSIMISTIC_WRITE);

            // Même voyage, même offre : la demande a déjà été traitée, on renvoie la même réservation
            List<Reservation> existantes = em.createQuery(
                    "select r from Reservation r where r.voyageId = :v and r.vol.id = :id", Reservation.class)
                    .setParameter("v", demande.getVoyageId()).setParameter("id", id).getResultList();
            if (!existantes.isEmpty()) {
                return existantes.get(0);
            }
            if (!x.isOuvert()) {
                throw MetierException.conflit("VOL_ANNULE", "Ce vol n'est plus proposé.");
            }
            int quantite = demande.getVoyageurs(); // Une place par voyageur
            if (x.getPlaces() - occupation(em, id, debut, fin) < quantite) {
                throw MetierException.conflit("VOL_COMPLET", "Il ne reste pas assez de places sur le vol " + x.getNumero() + " à ces dates.");
            }
            Reservation r = new Reservation();
            r.setVoyageId(demande.getVoyageId());
            r.setVol(x);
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

    private static Vol trouver(EntityManager em, Long id) {
        return trouver(em, id, LockModeType.NONE);
    }

    private static Vol trouver(EntityManager em, Long id, LockModeType verrou) {
        Vol x = em.find(Vol.class, id, verrou);
        if (x == null) {
            throw MetierException.introuvable("Le vol " + id + " n'existe pas.");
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

    /** Le vol est quotidien : on compte les places prises le jour de l'aller ou du retour. */
    private static int occupation(EntityManager em, Long id, LocalDate debut, LocalDate fin) {
        Long total = em.createQuery("select coalesce(sum(r.quantite), 0) from Reservation r"
                + " where r.vol.id = :id and (r.dateDebut = :debut or r.dateFin = :fin)"
                + " and (r.statut = :confirmee or r.creeLe > :limite)", Long.class)
                .setParameter("id", id).setParameter("debut", debut).setParameter("fin", fin)
                .setParameter("confirmee", Statut.CONFIRMEE).setParameter("limite", limiteExpiration())
                .getSingleResult();
        return total.intValue();
    }

    private static LocalDateTime limiteExpiration() {
        return LocalDateTime.now().minusMinutes(Reservation.EXPIRATION_MINUTES);
    }

    private static BigDecimal calculerMontant(Vol v, LocalDate debut, LocalDate fin, int quantite) {
        return v.getPrix().multiply(BigDecimal.valueOf(quantite));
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

    private static void valider(Vol x) {
        if (x == null) {
            throw MetierException.invalide("Le corps de la requête est vide.");
        }
        if (vide(x.getNumero()) || vide(x.getCompagnie()) || vide(x.getDepart()) || vide(x.getVille())) {
            throw MetierException.invalide("Le numéro, la compagnie, le départ et la ville sont obligatoires.");
        }
        if (x.getPrix() == null || x.getPrix().signum() <= 0 || x.getPlaces() < 0) {
            throw MetierException.invalide("Le prix doit être positif et le nombre de places ne peut pas être négatif.");
        }
    }

    private static boolean vide(String s) {
        return s == null || s.trim().isEmpty();
    }
}
