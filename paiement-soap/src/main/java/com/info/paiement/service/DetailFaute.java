package com.info.paiement.service;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlType;

/** Contenu de l'élément detail d'une faute SOAP. */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "DetailFaute", namespace = "http://service.paiement.info.com/")
public class DetailFaute {

    private String code;
    private String explication;

    public DetailFaute() {
    }

    public DetailFaute(String code, String explication) {
        this.code = code;
        this.explication = explication;
    }

    public String getCode() {
        return code;
    }

    public String getExplication() {
        return explication;
    }
}
