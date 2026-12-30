package com.info.facturation.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

import javax.jws.WebService;
import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;

import com.info.facturation.model.Facture;
import com.info.facturation.model.LigneFacture;

@WebService(endpointInterface = "com.info.facturation.service.FacturationService",
        targetNamespace = "http://service.facturation.info.com/")
public class FacturationServiceImpl implements FacturationService {

    private static final String EMISE = "EMISE";
    private static final String ANNULEE = "ANNULEE";

    private final EntityManagerFactory fabrique;

    public FacturationServiceImpl(EntityManagerFactory fabrique) {
        this.fabrique = fabrique;
    }

    @Override
    public String genererFacture(Facture demande) throws FactureInvalideFault {
        verifier(demande);
        return executer(em -> {
            Facture dejaEmise = chercher(em, "reference", demande.getReference());
            if (dejaEmise != null) {
                return dejaEmise.getNumero();
            }
            demande.setTotal(total(demande));
            demande.setDate(LocalDate.now().toString());
            demande.setStatut(EMISE);
            em.persist(demande);
            demande.setNumero(String.format("FA-%d-%05d", LocalDate.now().getYear(), demande.getId()));
            return demande.getNumero();
        });
    }

    @Override
    public Facture consulterFacture(String numero) throws FactureInvalideFault {
        Facture f = executer(em -> chercher(em, "numero", numero));
        if (f == null) {
            throw new FactureInvalideFault("Facture inconnue", "La facture " + numero + " n'existe pas.");
        }
        return f;
    }

    @Override
    public boolean annulerFacture(String numero) {
        return executer(em -> {
            Facture f = chercher(em, "numero", numero);
            if (f != null) {
                f.setStatut(ANNULEE);
            }
            return f != null;
        });
    }

    private static void verifier(Facture f) throws FactureInvalideFault {
        if (f == null || f.getReference() == null || f.getClient() == null || f.getObjet() == null || f.getLignes().isEmpty()) {
            throw new FactureInvalideFault("Facture incomplète", "Référence, client, objet et lignes sont obligatoires.");
        }
        // Une ligne peut être négative (une remise), mais pas le total
        for (LigneFacture l : f.getLignes()) {
            if (l.getLibelle() == null || l.getMontant() == null) {
                throw new FactureInvalideFault("Ligne incorrecte", "Chaque ligne demande un libellé et un montant.");
            }
        }
        if (total(f).signum() < 0) {
            throw new FactureInvalideFault("Total incorrect", "Le total ne peut pas être négatif.");
        }
    }

    private static BigDecimal total(Facture f) {
        return f.getLignes().stream().map(LigneFacture::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static Facture chercher(EntityManager em, String champ, String valeur) {
        // champ vaut toujours "reference" ou "numero", écrit dans cette classe
        List<Facture> liste = em.createQuery("select f from Facture f where f." + champ + " = :v", Facture.class)
                .setParameter("v", valeur).getResultList();
        return liste.isEmpty() ? null : liste.get(0);
    }

    private <T> T executer(Function<EntityManager, T> action) {
        EntityManager em = fabrique.createEntityManager();
        try {
            em.getTransaction().begin();
            T resultat = action.apply(em);
            em.getTransaction().commit();
            return resultat;
        } finally {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            em.close();
        }
    }
}
