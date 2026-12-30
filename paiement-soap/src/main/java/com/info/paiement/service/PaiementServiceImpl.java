package com.info.paiement.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import javax.jws.WebService;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.LockModeType;

import com.info.paiement.model.Compte;
import com.info.paiement.model.Transaction;

@WebService(endpointInterface = "com.info.paiement.service.PaiementService",
        targetNamespace = "http://service.paiement.info.com/")
public class PaiementServiceImpl implements PaiementService {

    /** Carte de démonstration qui simule une panne technique de la banque. */
    public static final String CARTE_PANNE = "4000000000000500";

    private final EntityManagerFactory fabrique;

    public PaiementServiceImpl(EntityManagerFactory fabrique) {
        this.fabrique = fabrique;
    }

    @Override
    public String autoriserPaiement(String reference, String numeroCarte, BigDecimal montant)
            throws CarteInvalideFault, FondsInsuffisantFault {
        if (numeroCarte == null || !numeroCarte.matches("\\d{16}")) {
            throw new CarteInvalideFault("Carte invalide",
                    new DetailFaute("CARTE_INVALIDE", "Le numéro de carte doit avoir 16 chiffres."));
        }
        if (numeroCarte.equals(CARTE_PANNE)) {
            throw new IllegalStateException("Panne technique simulée");
        }
        EntityManager em = fabrique.createEntityManager();
        try {
            em.getTransaction().begin();
            // Le compte est verrouillé : deux débits simultanés se suivent au lieu de se croiser
            Compte compte = em.find(Compte.class, numeroCarte, LockModeType.PESSIMISTIC_WRITE);
            if (compte == null) {
                throw new CarteInvalideFault("Carte invalide",
                        new DetailFaute("CARTE_INVALIDE", "Cette carte n'est pas reconnue par la banque."));
            }
            Transaction dejaFaite = chercher(em, reference);
            if (dejaFaite != null) {
                return dejaFaite.getIdTransaction();
            }
            if (compte.getSolde().compareTo(montant) < 0) {
                throw new FondsInsuffisantFault("Fonds insuffisants",
                        new DetailFaute("FONDS_INSUFFISANTS", "Le solde de la carte ne couvre pas le montant."));
            }
            compte.setSolde(compte.getSolde().subtract(montant));
            Transaction t = new Transaction();
            t.setIdTransaction("TX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            t.setReference(reference);
            t.setCompte(compte);
            t.setMontant(montant);
            t.setStatut(Transaction.AUTORISEE);
            t.setCreeLe(LocalDateTime.now());
            em.persist(t);
            em.getTransaction().commit();
            return t.getIdTransaction();
        } finally {
            fermer(em);
        }
    }

    @Override
    public boolean annulerPaiement(String reference) {
        EntityManager em = fabrique.createEntityManager();
        try {
            em.getTransaction().begin();
            Transaction t = chercher(em, reference);
            if (t == null) {
                return false;
            }
            em.refresh(t, LockModeType.PESSIMISTIC_WRITE);
            if (Transaction.AUTORISEE.equals(t.getStatut())) {
                Compte compte = em.find(Compte.class, t.getCompte().getNumeroCarte(), LockModeType.PESSIMISTIC_WRITE);
                em.refresh(compte);
                compte.setSolde(compte.getSolde().add(t.getMontant()));
                t.setStatut(Transaction.ANNULEE);
            }
            em.getTransaction().commit();
            return true;
        } finally {
            fermer(em);
        }
    }

    @Override
    public String consulterStatut(String idTransaction) {
        EntityManager em = fabrique.createEntityManager();
        try {
            Transaction t = em.find(Transaction.class, idTransaction);
            return t == null ? "INCONNUE" : t.getStatut();
        } finally {
            em.close();
        }
    }

    private static Transaction chercher(EntityManager em, String reference) {
        List<Transaction> liste = em.createQuery("select t from Transaction t where t.reference = :r", Transaction.class)
                .setParameter("r", reference).getResultList();
        return liste.isEmpty() ? null : liste.get(0);
    }

    private static void fermer(EntityManager em) {
        if (em.getTransaction().isActive()) {
            em.getTransaction().rollback();
        }
        em.close();
    }
}
