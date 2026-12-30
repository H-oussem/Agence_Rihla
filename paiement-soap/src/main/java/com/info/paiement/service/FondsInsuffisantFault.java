package com.info.paiement.service;

import javax.xml.ws.WebFault;

/** Le solde du compte ne couvre pas le montant. */
@WebFault(name = "FondsInsuffisantFault", targetNamespace = "http://service.paiement.info.com/")
public class FondsInsuffisantFault extends Exception {

    private static final long serialVersionUID = 1L;

    private final DetailFaute faultInfo;

    public FondsInsuffisantFault(String message, DetailFaute faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public FondsInsuffisantFault(String message, DetailFaute faultInfo, Throwable cause) {
        super(message, cause);
        this.faultInfo = faultInfo;
    }

    public DetailFaute getFaultInfo() {
        return faultInfo;
    }
}
