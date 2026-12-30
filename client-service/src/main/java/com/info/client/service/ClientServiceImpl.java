package com.info.client.service;

import java.util.List;

import javax.persistence.EntityManager;

import com.info.client.model.Client;
import com.info.client.model.Identifiants;
import com.info.client.model.Inscription;
import com.info.client.model.Session;
import com.info.commun.Jeton;
import com.info.commun.JpaUtil;
import com.info.commun.MetierException;
import com.info.commun.Utilisateur;

public class ClientServiceImpl implements ClientService {

    /** Durée d'une session. */
    private static final int DUREE_MINUTES = 120;

    @Override
    public List<Client> getAllClients() {
        return JpaUtil.executer(em -> em.createQuery("select c from Client c order by c.id", Client.class).getResultList());
    }

    @Override
    public List<Client> getClientsByEmail(String email) {
        return JpaUtil.executer(em -> chercherParEmail(em, email));
    }

    @Override
    public Client getClient(Long id) {
        return JpaUtil.executer(em -> trouver(em, id));
    }

    @Override
    public Client addClient(Inscription demande, String role) {
        valider(demande);
        verifierMotDePasse(demande.getMotDePasse());
        return JpaUtil.executer(em -> {
            Client client = new Client();
            copier(em, demande, client);
            client.setMotDePasse(MotDePasse.empreinte(demande.getMotDePasse()));
            client.setRole(role);
            em.persist(client);
            return client;
        });
    }

    @Override
    public Client updateClient(Long id, Inscription demande) {
        valider(demande);
        if (demande.getMotDePasse() != null) {
            verifierMotDePasse(demande.getMotDePasse());
        }
        return JpaUtil.executer(em -> {
            Client c = trouver(em, id);
            copier(em, demande, c);
            if (demande.getMotDePasse() != null) {
                c.setMotDePasse(MotDePasse.empreinte(demande.getMotDePasse()));
            }
            return c;
        });
    }

    @Override
    public Session ouvrirSession(Identifiants i) {
        if (i == null || i.getEmail() == null || i.getMotDePasse() == null) {
            throw MetierException.invalide("L'e-mail et le mot de passe sont obligatoires.");
        }
        List<Client> trouves = getClientsByEmail(i.getEmail());
        if (trouves.isEmpty() || !MotDePasse.verifier(i.getMotDePasse(), trouves.get(0).getMotDePasse())) {
            // Même réponse dans les deux cas : on ne dit pas si l'e-mail existe
            throw new MetierException(401, "IDENTIFIANTS_INCORRECTS", "L'e-mail ou le mot de passe est incorrect.", null);
        }
        Client c = trouves.get(0);
        return new Session(Jeton.creer(new Utilisateur(c.getId(), c.getEmail(), c.getRole()), DUREE_MINUTES), c);
    }

    @Override
    public void deleteClient(Long id) {
        JpaUtil.executer(em -> {
            em.remove(trouver(em, id));
            return null;
        });
    }

    // ---------- Méthodes internes ----------

    private static Client trouver(EntityManager em, Long id) {
        Client c = em.find(Client.class, id);
        if (c == null) {
            throw MetierException.introuvable("Le client " + id + " n'existe pas.");
        }
        return c;
    }

    private static List<Client> chercherParEmail(EntityManager em, String email) {
        // Paramètre nommé : la valeur n'est jamais collée dans la requête, donc pas d'injection SQL
        return em.createQuery("select c from Client c where c.email = :email", Client.class)
                .setParameter("email", email.trim().toLowerCase()).getResultList();
    }

    private static void verifierEmailLibre(EntityManager em, String email, Long idActuel) {
        for (Client autre : chercherParEmail(em, email)) {
            if (!autre.getId().equals(idActuel)) {
                throw MetierException.conflit("EMAIL_DEJA_UTILISE", "Un client utilise déjà cet e-mail.");
            }
        }
    }

    private static void copier(EntityManager em, Inscription demande, Client c) {
        String email = demande.getEmail().trim().toLowerCase();
        verifierEmailLibre(em, email, c.getId());
        c.setNom(demande.getNom().trim());
        c.setEmail(email);
        c.setTelephone(demande.getTelephone());
    }

    private static void verifierMotDePasse(String motDePasse) {
        if (motDePasse == null || motDePasse.length() < 8) {
            throw MetierException.invalide("Le mot de passe doit avoir au moins 8 caractères.");
        }
    }

    private static void valider(Inscription c) {
        if (c == null || c.getNom() == null || c.getNom().trim().isEmpty()) {
            throw MetierException.invalide("Le nom est obligatoire.");
        }
        if (c.getEmail() == null || !c.getEmail().trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw MetierException.invalide("L'e-mail n'est pas valide.");
        }
    }
}
