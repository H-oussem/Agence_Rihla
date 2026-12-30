package com.info.facturation;

import java.util.HashMap;
import java.util.Map;

import javax.persistence.EntityManagerFactory;
import javax.persistence.Persistence;
import javax.xml.ws.Endpoint;

import com.info.facturation.service.FacturationServiceImpl;

/** Publie le service SOAP de facturation. WSDL : http://localhost:8889/ws/facturation?wsdl */
public class SOAPPublisher {

    private static final String ADRESSE = "http://localhost:8889/ws/facturation";

    public static void main(String[] args) {
        Map<String, String> reglages = new HashMap<>();
        remplacer(reglages, "javax.persistence.jdbc.user", System.getenv("DB_USER"));
        remplacer(reglages, "javax.persistence.jdbc.password", System.getenv("DB_PASSWORD"));
        EntityManagerFactory fabrique = Persistence.createEntityManagerFactory("facturesPU", reglages);

        Endpoint.publish(ADRESSE, new FacturationServiceImpl(fabrique));
        System.out.println("Service de facturation publié : " + ADRESSE + "?wsdl");
    }

    private static void remplacer(Map<String, String> reglages, String cle, String valeur) {
        if (valeur != null) {
            reglages.put(cle, valeur);
        }
    }
}
