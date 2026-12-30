package com.info.voyage.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.Test;

import com.info.voyage.partenaire.Offre;

public class ChoixRemplacementTest {

    private final Offre perdue = offre(1, 4, "hôtel", 1000);

    @Test
    public void prefereLeMemeNiveauPuisLePrixLePlusProche() {
        assertEquals(Arrays.asList(4L, 3L, 2L), classer(300,
                offre(2, 5, "hôtel", 1010), offre(3, 4, "hôtel", 1200), offre(4, 4, "hôtel", 950)));
    }

    @Test
    public void neDescendDeNiveauQuEnDernierRecours() {
        assertEquals(Arrays.asList(3L, 2L), classer(300,
                offre(2, 3, "hôtel", 1000), offre(3, 5, "hôtel", 1300)));
    }

    @Test
    public void nePerdJamaisDeuxNiveaux() {
        assertTrue(classer(300, offre(2, 2, "hôtel", 500)).isEmpty());
    }

    @Test
    public void ecarteCeQuiDepasseLeSupplement() {
        assertEquals(Collections.singletonList(2L), classer(100,
                offre(2, 4, "hôtel", 1100), offre(3, 4, "hôtel", 1101)));
    }

    @Test
    public void prefereLaMemeFamille() {
        assertEquals(Arrays.asList(3L, 2L), classer(100,
                offre(2, 4, "autre", 1000), offre(3, 4, "hôtel", 1090)));
    }

    @Test
    public void neProposeJamaisLOffrePerdue() {
        assertTrue(classer(100, offre(1, 4, "hôtel", 1000)).isEmpty());
    }

    private List<Long> classer(int supplement, Offre... candidates) {
        return ChoixRemplacement.classer(perdue, Arrays.asList(candidates), BigDecimal.valueOf(supplement))
                .stream().map(Offre::getId).collect(Collectors.toList());
    }

    private static Offre offre(long id, int niveau, String famille, int montant) {
        Offre o = new Offre();
        o.setId(id);
        o.setNiveau(niveau);
        o.setFamille(famille);
        o.setMontant(BigDecimal.valueOf(montant));
        return o;
    }
}
