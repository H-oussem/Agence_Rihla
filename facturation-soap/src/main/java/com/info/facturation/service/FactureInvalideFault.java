package com.info.facturation.service;

import javax.xml.ws.WebFault;

/** La facture demandée n'existe pas, ou ses lignes sont incorrectes. */
@WebFault(name = "FactureInvalideFault", targetNamespace = "http://service.facturation.info.com/")
public class FactureInvalideFault extends Exception {

    private static final long serialVersionUID = 1L;

    private final String faultInfo;

    public FactureInvalideFault(String message, String faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public FactureInvalideFault(String message, String faultInfo, Throwable cause) {
        super(message, cause);
        this.faultInfo = faultInfo;
    }

    public String getFaultInfo() {
        return faultInfo;
    }
}
