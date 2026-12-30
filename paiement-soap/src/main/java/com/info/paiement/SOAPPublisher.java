package com.info.paiement;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import javax.persistence.EntityManager;
import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;
import javax.xml.ws.Endpoint;

import com.info.paiement.model.Compte;
import com.info.paiement.service.PaiementServiceImpl;

/** Publie le service SOAP de la banque, comme au TP1. WSDL : http://localhost:8888/ws/paiement?wsdl */
public class SOAPPublisher {

    private static final String ADRESSE = "http://localhost:8888/ws/paiement";

    public static void main(String[] args) {
        Map<String, String> reglages = new HashMap<>();
        remplacer(reglages, "javax.persistence.jdbc.user", System.getenv("DB_USER"));
        remplacer(reglages, "javax.persistence.jdbc.password", System.getenv("DB_PASSWORD"));
        EntityManagerFactory fabrique = Persistence.createEntityManagerFactory("banquePU", reglages);
        creerComptes(fabrique);

        Endpoint.publish(ADRESSE, new PaiementServiceImpl(fabrique));
        System.out.println("Service de paiement publié : " + ADRESSE + "?wsdl");
    }

    private static void remplacer(Map<String, String> reglages, String cle, String valeur) {
        if (valeur != null) {
            reglages.put(cle, valeur);
        }
    }

    private static void creerComptes(EntityManagerFactory fabrique) {
        EntityManager em = fabrique.createEntityManager();
        em.getTransaction().begin();
        creer(em, "4000000000000001", "500000");
        creer(em, "4000000000000002", "100");
        em.getTransaction().commit();
        em.close();
    }

    /** Crée la carte de démonstration, ou lui rend son solde de départ si des voyages l'ont entamé. */
    private static void creer(EntityManager em, String carte, String solde) {
        Compte c = em.find(Compte.class, carte);
        if (c == null) {
            c = new Compte();
            c.setNumeroCarte(carte);
            c.setSolde(new BigDecimal(solde));
            em.persist(c);
        } else if (c.getSolde().compareTo(new BigDecimal(solde)) < 0) {
            c.setSolde(new BigDecimal(solde));
        }
    }
}
