package com.info.client.model;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

import org.codehaus.jackson.annotate.JsonIgnore;

@Entity
public class Client {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nom;

    /** Unique : c'est avec son e-mail qu'un client retrouve ses voyages. */
    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(length = 20)
    private String telephone;

    /** Empreinte PBKDF2 du mot de passe, jamais le mot de passe lui-même. Absente du JSON. */
    @JsonIgnore
    @Column(length = 120)
    private String motDePasse;

    /** CLIENT ou AGENT. Aucune requête ne permet de le choisir. */
    @Column(length = 10)
    private String role;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    @JsonIgnore
    public String getMotDePasse() {
        return motDePasse;
    }

    @JsonIgnore
    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }
}
