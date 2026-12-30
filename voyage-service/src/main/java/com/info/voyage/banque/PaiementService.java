package com.info.voyage.banque;

import java.math.BigDecimal;

import javax.jws.WebMethod;
import javax.jws.WebParam;
import javax.jws.WebService;
import javax.jws.soap.SOAPBinding;

/**
 * Vue du contrat WSDL de la banque, côté client.
 * C'est une copie : voyage-service dépend du contrat, pas du code de la banque.
 */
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
