package com.info.voyage.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Consumer;

import com.info.commun.JpaUtil;
import com.info.commun.MetierException;
import com.info.voyage.model.Etape;
import com.info.voyage.model.Etape.Resultat;
import com.info.voyage.model.Prestation;
import com.info.voyage.model.TypePrestation;
import com.info.voyage.model.Voyage;

/**
 * Accès à la base des voyages. Chaque étape est enregistrée tout de suite, dans sa propre transaction :
 * si le service s'arrête au milieu, le journal montre où il en était.
 */
class VoyageDao {

    Voyage creer(Voyage v) {
        return JpaUtil.executer(em -> {
            em.persist(v);
            return v;
        });
    }

    Voyage trouver(Long id) {
        return JpaUtil.executer(em -> {
            Voyage v = em.find(Voyage.class, id);
            if (v == null) {
                throw MetierException.introuvable("Le voyage " + id + " n'existe pas.");
            }
            return v;
        });
    }

    List<Voyage> lister(Long clientId) {
        return JpaUtil.executer(em -> em.createQuery("select distinct v from Voyage v"
                + " where :c is null or v.clientId = :c order by v.id desc", Voyage.class)
                .setParameter("c", clientId).getResultList());
    }

    /** Les voyages restés EN_ATTENTE, donc interrompus, créés avant ce moment. */
    List<Long> interrompus(LocalDateTime avant) {
        return JpaUtil.executer(em -> em.createQuery("select v.id from Voyage v"
                + " where v.statut = :attente and v.creeLe < :avant order by v.id", Long.class)
                .setParameter("attente", Voyage.Statut.EN_ATTENTE).setParameter("avant", avant).getResultList());
    }

    /** Les voyages confirmés, pas encore terminés, qui utilisent cette offre. */
    List<Long> touches(TypePrestation type, Long offreId) {
        return JpaUtil.executer(em -> em.createQuery("select v.id from Voyage v join v.prestations p"
                + " where v.statut = :confirme and v.fin >= current_date"
                + " and p.type = :type and p.offreId = :offre and p.statut = :active order by v.id", Long.class)
                .setParameter("confirme", Voyage.Statut.CONFIRMEE).setParameter("type", type)
                .setParameter("offre", offreId).setParameter("active", Prestation.Statut.CONFIRMEE)
                .getResultList());
    }

    Voyage modifier(Long id, Consumer<Voyage> changement) {
        return JpaUtil.executer(em -> {
            Voyage v = em.find(Voyage.class, id);
            changement.accept(v);
            return v;
        });
    }

    void noter(Long id, String service, Resultat resultat, TypePrestation type, String message) {
        modifier(id, v -> v.getEtapes().add(new Etape(service, resultat, type, message)));
    }

    /** Ajoute une prestation et l'étape qui l'explique. */
    void ajouter(Long id, Prestation p, Etape etape) {
        modifier(id, v -> {
            v.getPrestations().add(p);
            v.getEtapes().add(etape);
        });
    }

    void changerStatut(Long id, Long prestationId, Prestation.Statut statut) {
        modifier(id, v -> v.getPrestations().stream().filter(p -> p.getId().equals(prestationId))
                .forEach(p -> p.setStatut(statut)));
    }
}
