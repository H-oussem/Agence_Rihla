package com.info.voyage.model;

import java.time.LocalDateTime;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

/** Une ligne du journal : ce que l'orchestrateur a fait, avec quel service, et le résultat. */
@Entity
public class Etape {

    public enum Resultat { OK, ECHEC, REMPLACEMENT, COMPENSATION }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime moment;

    @Column(nullable = false, length = 30)
    private String service;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Resultat resultat;

    /** Élément du voyage concerné, s'il y en a un. */
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private TypePrestation type;

    @Column(nullable = false, length = 300)
    private String message;

    public Etape() {
    }

    public Etape(String service, Resultat resultat, TypePrestation type, String message) {
        this.moment = LocalDateTime.now();
        this.service = service;
        this.resultat = resultat;
        this.type = type;
        this.message = message;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getMoment() {
        return moment;
    }

    public void setMoment(LocalDateTime moment) {
        this.moment = moment;
    }

    public String getService() {
        return service;
    }

    public void setService(String service) {
        this.service = service;
    }

    public Resultat getResultat() {
        return resultat;
    }

    public void setResultat(Resultat resultat) {
        this.resultat = resultat;
    }

    public TypePrestation getType() {
        return type;
    }

    public void setType(TypePrestation type) {
        this.type = type;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
