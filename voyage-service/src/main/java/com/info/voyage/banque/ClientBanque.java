package com.info.voyage.banque;

import java.math.BigDecimal;

import javax.xml.namespace.QName;
import javax.xml.ws.WebServiceException;
import javax.xml.ws.soap.SOAPFaultException;

import com.info.commun.Config;
import com.info.voyage.partenaire.ServiceIndisponibleException;
import com.info.voyage.partenaire.ServiceSoap;

/** Client SOAP de la banque. */
public class ClientBanque {

    private static final String SERVICE = "paiement-soap";
    private static final QName NOM = new QName("http://service.paiement.info.com/", "PaiementServiceImplService");

    private static PaiementService port() {
        return ServiceSoap.port(SERVICE, Config.lire("service.paiement", null), NOM, PaiementService.class);
    }

    /**
     * Une seconde tentative est sans risque : la banque reconnaît la référence et ne débite qu'une fois.
     * ServiceIndisponibleException : la demande n'est jamais partie.
     * PaiementIncertainException : elle est partie, mais sans réponse.
     */
    public String autoriser(String reference, String carte, BigDecimal montant)
            throws CarteInvalideFault, FondsInsuffisantFault {
        PaiementService port = port();
        for (int essai = 1; ; essai++) {
            try {
                return port.autoriserPaiement(reference, carte, montant);
            } catch (SOAPFaultException e) {
                if (essai == 2) {
                    throw new PaiementIncertainException(); // La première demande a peut-être débité la carte
                }
                throw e; // La banque a répondu par une panne technique : inutile d'insister
            } catch (WebServiceException e) {
                if (essai == 2) {
                    throw new PaiementIncertainException();
                }
            }
        }
    }

    /** Renvoie true si un paiement portait cette référence et qu'il est maintenant remboursé. */
    public boolean rembourser(String reference) {
        try {
            return port().annulerPaiement(reference);
        } catch (WebServiceException e) {
            throw new ServiceIndisponibleException(SERVICE);
        }
    }

    public void verifier() {
        port();
    }
}
