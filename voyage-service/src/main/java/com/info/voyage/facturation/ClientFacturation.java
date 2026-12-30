package com.info.voyage.facturation;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;

import javax.xml.namespace.QName;
import javax.xml.ws.WebServiceException;

import com.info.commun.Config;
import com.info.voyage.model.Prestation;
import com.info.voyage.model.Voyage;
import com.info.voyage.partenaire.ServiceIndisponibleException;
import com.info.voyage.partenaire.ServiceSoap;

/** Client SOAP de la facturation. Chaque appel est tenté deux fois. */
public class ClientFacturation {

    private static final String SERVICE = "facturation-soap";
    private static final QName NOM = new QName("http://service.facturation.info.com/", "FacturationServiceImplService");

    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static FacturationService port() {
        return ServiceSoap.port(SERVICE, Config.lire("service.facturation", null), NOM, FacturationService.class);
    }

    /** Facture ce que le client a acheté. Le service reconnaît la référence : jamais deux factures. */
    public String generer(Voyage v) {
        Facture f = new Facture();
        f.setReference(v.getReference());
        f.setClient(v.getClientNom());
        f.setObjet("Voyage Tunis - " + v.getDestination() + ", du " + JOUR.format(v.getDebut())
                + " au " + JOUR.format(v.getFin()) + ", " + v.getVoyageurs() + (v.getVoyageurs() > 1 ? " voyageurs" : " voyageur"));
        BigDecimal somme = BigDecimal.ZERO;
        for (Prestation p : v.getPrestations()) {
            if (p.isActive()) {
                f.getLignes().add(ligne(p.getNom() + " (" + p.getDetail() + ")", p.getMontant()));
                somme = somme.add(p.getMontant());
            }
        }
        // Facture faite après une réparation : le total doit rester ce que le client a payé
        BigDecimal ecart = v.getMontantPaye().subtract(somme);
        if (ecart.signum() != 0) {
            f.getLignes().add(ligne(ecart.signum() < 0 ? "Différence payée par l'agence" : "Écart avec le prix payé", ecart));
        }
        return deuxFois(port -> {
            try {
                return port.genererFacture(f);
            } catch (FactureInvalideFault e) {
                throw new IllegalStateException(e.getFaultInfo(), e);
            }
        });
    }

    private static LigneFacture ligne(String libelle, BigDecimal montant) {
        LigneFacture l = new LigneFacture();
        l.setLibelle(libelle);
        l.setMontant(montant);
        return l;
    }

    public Facture consulter(String numero) {
        return deuxFois(port -> {
            try {
                return port.consulterFacture(numero);
            } catch (FactureInvalideFault e) {
                throw new IllegalStateException(e.getFaultInfo(), e);
            }
        });
    }

    public void annuler(String numero) {
        deuxFois(port -> port.annulerFacture(numero));
    }

    public void verifier() {
        port();
    }

    private static <T> T deuxFois(Function<FacturationService, T> appel) {
        for (int essai = 1; ; essai++) {
            try {
                return appel.apply(port());
            } catch (WebServiceException | ServiceIndisponibleException e) {
                if (essai == 2) {
                    throw new ServiceIndisponibleException(SERVICE);
                }
            }
        }
    }
}
