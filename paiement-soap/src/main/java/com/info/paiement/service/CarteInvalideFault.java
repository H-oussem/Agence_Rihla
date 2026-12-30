package com.info.paiement.service;

import javax.xml.ws.WebFault;

/** La carte n'existe pas ou son numéro est mal formé. */
@WebFault(name = "CarteInvalideFault", targetNamespace = "http://service.paiement.info.com/")
public class CarteInvalideFault extends Exception {

    private static final long serialVersionUID = 1L;

    private final DetailFaute faultInfo;

    public CarteInvalideFault(String message, DetailFaute faultInfo) {
        super(message);
        this.faultInfo = faultInfo;
    }

    public CarteInvalideFault(String message, DetailFaute faultInfo, Throwable cause) {
        super(message, cause);
        this.faultInfo = faultInfo;
    }

    public DetailFaute getFaultInfo() {
        return faultInfo;
    }
}
