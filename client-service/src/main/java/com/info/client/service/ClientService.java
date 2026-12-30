package com.info.client.service;

import java.util.List;

import com.info.client.model.Client;
import com.info.client.model.Identifiants;
import com.info.client.model.Inscription;
import com.info.client.model.Session;

public interface ClientService {

    List<Client> getAllClients();

    List<Client> getClientsByEmail(String email);

    Client getClient(Long id);

    /** Le rôle est donné par le code appelant, jamais par la requête. */
    Client addClient(Inscription demande, String role);

    /** Le mot de passe ne change que s'il est présent. */
    Client updateClient(Long id, Inscription demande);

    /** Vérifie le mot de passe et renvoie un jeton JWT. */
    Session ouvrirSession(Identifiants identifiants);

    void deleteClient(Long id);
}
