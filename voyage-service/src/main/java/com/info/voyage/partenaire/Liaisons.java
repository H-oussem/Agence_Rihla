package com.info.voyage.partenaire;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;

import com.info.commun.MetierException;

/**
 * Les liaisons entre voyage-service et les services qu'il appelle.
 *
 * Pour la démonstration, un agent peut en couper une : voyage-service se comporte alors exactement
 * comme si l'autre service ne répondait plus, sans qu'il faille l'arrêter. Rien n'est enregistré :
 * un redémarrage rétablit tout.
 */
public final class Liaisons {

    private static final List<String> CONNUES = Arrays.asList("client-service", "vol-service", "hotel-service",
            "voiture-service", "paiement-soap", "facturation-soap");

    private static final Set<String> COUPEES = new ConcurrentSkipListSet<>();

    private Liaisons() {
    }

    public static Set<String> coupees() {
        return COUPEES;
    }

    public static void couper(String service) {
        COUPEES.add(connue(service));
    }

    public static void retablir(String service) {
        COUPEES.remove(connue(service));
    }

    /** Appelé avant chaque requête vers un autre service. */
    static void verifier(String service) {
        if (COUPEES.contains(service)) {
            throw new ServiceIndisponibleException(service);
        }
    }

    private static String connue(String service) {
        if (!CONNUES.contains(service)) {
            throw MetierException.introuvable("Aucune liaison ne porte le nom " + service + ".");
        }
        return service;
    }
}
