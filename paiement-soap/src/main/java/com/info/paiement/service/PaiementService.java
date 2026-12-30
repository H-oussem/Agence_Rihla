package com.info.paiement.service;

import java.math.BigDecimal;

import javax.jws.WebMethod;
import javax.jws.WebParam;
import javax.jws.WebService;
import javax.jws.soap.SOAPBinding;

/** Contrat du service hérité de la banque. Le WSDL est généré à partir de cette interface. */
@WebService(targetNamespace = "http://service.paiement.info.com/")
@SOAPBinding(style = SOAPBinding.Style.RPC)
public interface PaiementService {

    /** Débite la carte et renvoie l'identifiant de la transaction. */
    @WebMethod
    String autoriserPaiement(@WebParam(name = "reference") String reference,
            @WebParam(name = "numeroCarte") String numeroCarte,
            @WebParam(name = "montant") BigDecimal montant)
            throws CarteInvalideFault, FondsInsuffisantFault;

    /**
     * Rembourse le paiement fait avec cette référence. Renvoie true s'il existait.
     * L'appelant connaît sa référence même s'il n'a jamais reçu l'identifiant de la transaction.
     */
    @WebMethod
    boolean annulerPaiement(@WebParam(name = "reference") String reference);

    /** Renvoie AUTORISEE, ANNULEE ou INCONNUE. */
    @WebMethod
    String consulterStatut(@WebParam(name = "idTransaction") String idTransaction);
}
