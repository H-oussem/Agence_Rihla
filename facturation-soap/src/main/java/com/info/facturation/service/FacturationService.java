package com.info.facturation.service;

import javax.jws.WebMethod;
import javax.jws.WebParam;
import javax.jws.WebService;
import javax.jws.soap.SOAPBinding;

import com.info.facturation.model.Facture;

/** Contrat du logiciel de comptabilité hérité. Le WSDL est généré à partir de cette interface. */
@WebService(targetNamespace = "http://service.facturation.info.com/")
@SOAPBinding(style = SOAPBinding.Style.RPC)
public interface FacturationService {

    /** Émet la facture et renvoie son numéro. La même référence renvoie toujours le même numéro. */
    @WebMethod
    String genererFacture(@WebParam(name = "facture") Facture facture) throws FactureInvalideFault;

    /** Renvoie la facture complète. */
    @WebMethod
    Facture consulterFacture(@WebParam(name = "numero") String numero) throws FactureInvalideFault;

    /** Marque la facture ANNULEE. Renvoie true si elle existait. */
    @WebMethod
    boolean annulerFacture(@WebParam(name = "numero") String numero);
}
