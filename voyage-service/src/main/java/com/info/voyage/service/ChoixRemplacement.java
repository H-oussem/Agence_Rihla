package com.info.voyage.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import com.info.voyage.partenaire.Offre;

/**
 * La règle qui choisit un remplacement. Elle ne fait aucun appel réseau, donc elle se teste seule.
 *
 * 1. On écarte ce qui dépasse le supplément accepté et ce qui perd plus d'un niveau.
 * 2. On préfère un niveau au moins égal, puis le plus proche.
 * 3. On préfère la même famille (même moment de la journée, même catégorie de voiture).
 * 4. À égalité, on prend le prix le plus proche.
 */
public final class ChoixRemplacement {

    private ChoixRemplacement() {
    }

    public static List<Offre> classer(Offre perdue, List<Offre> candidates, BigDecimal supplementMax) {
        BigDecimal plafond = perdue.getMontant().add(supplementMax);
        return candidates.stream()
                .filter(o -> !o.getId().equals(perdue.getId()))
                .filter(o -> o.getMontant().compareTo(plafond) <= 0)
                .filter(o -> o.getNiveau() >= perdue.getNiveau() - 1)
                .sorted(Comparator
                        .comparing((Offre o) -> o.getNiveau() < perdue.getNiveau())
                        .thenComparing(o -> Math.abs(o.getNiveau() - perdue.getNiveau()))
                        .thenComparing(o -> !o.getFamille().equals(perdue.getFamille()))
                        .thenComparing(o -> o.getMontant().subtract(perdue.getMontant()).abs()))
                .collect(Collectors.toList());
    }
}
