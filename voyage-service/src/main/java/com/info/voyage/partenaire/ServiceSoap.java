package com.info.voyage.partenaire;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Map;

import javax.xml.namespace.QName;
import javax.xml.ws.BindingProvider;
import javax.xml.ws.Service;
import javax.xml.ws.WebServiceException;

/** Ouvre un service SOAP comme au TP1 : URL du WSDL, QName, puis Service.create. */
public final class ServiceSoap {

    private static final int CONNEXION_MS = 2000;
    private static final int LECTURE_MS = 5000;

    private ServiceSoap() {
    }

    public static <T> T port(String nom, String wsdl, QName service, Class<T> contrat) {
        Liaisons.verifier(nom);
        try {
            T port = Service.create(new URL(wsdl), service).getPort(contrat);
            Map<String, Object> contexte = ((BindingProvider) port).getRequestContext();
            contexte.put("com.sun.xml.internal.ws.connect.timeout", CONNEXION_MS);
            contexte.put("com.sun.xml.internal.ws.request.timeout", LECTURE_MS);
            return port;
        } catch (MalformedURLException e) {
            throw new IllegalStateException("Adresse invalide pour " + nom, e);
        } catch (WebServiceException e) {
            throw new ServiceIndisponibleException(nom);
        }
    }
}
