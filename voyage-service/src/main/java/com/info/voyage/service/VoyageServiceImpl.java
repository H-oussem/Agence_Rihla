package com.info.voyage.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.codehaus.jackson.JsonNode;

import com.info.commun.Config;
import com.info.commun.Evenement;
import com.info.commun.MetierException;
import com.info.voyage.banque.ClientBanque;
import com.info.voyage.facturation.ClientFacturation;
import com.info.voyage.facturation.Facture;
import com.info.voyage.model.DemandeVoyage;
import com.info.voyage.model.TypePrestation;
import com.info.voyage.model.Voyage;
import com.info.voyage.partenaire.AppelRest;
import com.info.voyage.partenaire.Offre;
import com.info.voyage.partenaire.Partenaire;
import com.info.voyage.partenaire.ServiceIndisponibleException;

public class VoyageServiceImpl implements VoyageService {

    /** Une annulation et une réparation du même voyage ne doivent pas se croiser. */
    private static final Object VERROU = new Object();

    /** Les réparations se font en arrière-plan, l'une après l'autre. */
    private static final ExecutorService REPARATIONS = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "reparations");
        t.setDaemon(true);
        return t;
    });

    private final VoyageDao dao = new VoyageDao();
    private final Orchestrateur orchestrateur = new Orchestrateur();
    private final ClientFacturation facturation = new ClientFacturation();

    @Override
    public List<Voyage> getAllVoyages(Long clientId) {
        return dao.lister(clientId);
    }

    @Override
    public Voyage getVoyage(Long id) {
        return dao.trouver(id);
    }

    @Override
    public Voyage addVoyage(DemandeVoyage d) {
        valider(d);
        try {
            JsonNode client = lireClient(d.getClientId());
            Voyage v = new Voyage();
            v.setReference("RH-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
            v.setClientId(d.getClientId());
            v.setClientNom(client.get("nom").asText());
            v.setClientEmail(client.get("email").asText());
            v.setDebut(d.getDebut());
            v.setFin(d.getFin());
            v.setVoyageurs(d.getVoyageurs());
            v.setSupplementMax(d.getSupplementMax() == null ? BigDecimal.ZERO : d.getSupplementMax());
            v.setStatut(Voyage.Statut.EN_ATTENTE);
            v.setCreeLe(LocalDateTime.now());

            Map<TypePrestation, Offre> choix = lireOffres(d, v);
            v.setDestination(choix.get(TypePrestation.HOTEL).getVille());
            v.setMontantPrevu(choix.values().stream().map(Offre::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add));
            return orchestrateur.reserver(v, choix, d.getNumeroCarte());
        } catch (ServiceIndisponibleException e) {
            throw new MetierException(503, "SERVICE_INDISPONIBLE",
                    e.getMessage() + " Rien n'a été réservé, vous pouvez réessayer.", null);
        }
    }

    @Override
    public void deleteVoyage(Long id) {
        synchronized (VERROU) {
            Voyage v = dao.trouver(id);
            if (v.getStatut() != Voyage.Statut.CONFIRMEE && v.getStatut() != Voyage.Statut.A_TRAITER) {
                throw MetierException.conflit("VOYAGE_NON_ANNULABLE", "Ce voyage est déjà annulé ou encore en cours.");
            }
            if (!v.getDebut().isAfter(LocalDate.now())) {
                throw MetierException.conflit("VOYAGE_COMMENCE", "Un voyage commencé ne peut plus être annulé.");
            }
            orchestrateur.annuler(id);
        }
    }

    @Override
    public Facture getFacture(Long id) {
        String numero = dao.trouver(id).getNumeroFacture();
        if (numero == null) {
            throw MetierException.introuvable("Ce voyage n'a pas encore de facture.");
        }
        try {
            return facturation.consulter(numero);
        } catch (ServiceIndisponibleException e) {
            throw new MetierException(503, "SERVICE_INDISPONIBLE", e.getMessage(), null);
        }
    }

    @Override
    public Facture addFacture(Long id) {
        synchronized (VERROU) {
            Voyage v = dao.trouver(id);
            if (v.getStatut() != Voyage.Statut.CONFIRMEE || v.getNumeroFacture() != null) {
                throw MetierException.conflit("FACTURE_IMPOSSIBLE", "Ce voyage a déjà une facture, ou n'est pas confirmé.");
            }
            if (!orchestrateur.facturer(id)) {
                throw new MetierException(503, "SERVICE_INDISPONIBLE", "facturation-soap ne répond pas.", null);
            }
        }
        return getFacture(id);
    }

    @Override
    public Voyage reparer(Long id, BigDecimal supplementMax) {
        if (supplementMax == null || supplementMax.signum() < 0) {
            throw MetierException.invalide("supplementMax est obligatoire et ne peut pas être négatif.");
        }
        synchronized (VERROU) {
            if (dao.trouver(id).getStatut() != Voyage.Statut.A_TRAITER) {
                throw MetierException.conflit("RIEN_A_REPARER", "Ce voyage n'attend pas de réparation.");
            }
            if (!orchestrateur.reparerALaMain(id, supplementMax)) {
                throw MetierException.conflit("AUCUN_REMPLACEMENT",
                        "Aucun équivalent libre dans cette limite. Augmentez-la, ou annulez le voyage.");
            }
        }
        return dao.trouver(id);
    }

    @Override
    public List<Offre> getEquivalents(Long id, Long prestationId) {
        try {
            return orchestrateur.equivalents(id, prestationId);
        } catch (ServiceIndisponibleException e) {
            throw new MetierException(503, "SERVICE_INDISPONIBLE", e.getMessage(), null);
        }
    }

    @Override
    public Voyage choisir(Long id, Long prestationId, Long offreId) {
        if (offreId == null) {
            throw MetierException.invalide("offreId est obligatoire.");
        }
        synchronized (VERROU) {
            try {
                orchestrateur.choisir(id, prestationId, offreId);
            } catch (ServiceIndisponibleException e) {
                throw new MetierException(503, "SERVICE_INDISPONIBLE",
                        e.getMessage() + " Votre voyage n'a pas changé.", null);
            }
        }
        return dao.trouver(id);
    }

    @Override
    public void reprendreApresPanne() {
        LocalDateTime demarrage = LocalDateTime.now();
        REPARATIONS.submit(() -> {
            // Les autres services démarrent en même temps que nous : on les attend deux minutes au plus
            for (int i = 0; i < 60 && !partenairesPrets(); i++) {
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            synchronized (VERROU) {
                orchestrateur.reprendre(demarrage);
            }
        });
    }

    @Override
    public void traiter(Evenement e) {
        if (e == null || e.getEvent() == null) {
            throw MetierException.invalide("Le champ event est obligatoire.");
        }
        if (!"OffreFermee".equals(e.getEvent())) {
            return; // Cet événement ne nous concerne pas
        }
        TypePrestation type;
        Long offreId;
        try {
            type = TypePrestation.valueOf(e.texte("type"));
            offreId = Long.valueOf(e.texte("offreId"));
        } catch (IllegalArgumentException ex) {
            throw MetierException.invalide("OffreFermee demande un type (VOL, HOTEL, VOITURE) et un offreId.");
        }
        REPARATIONS.submit(() -> {
            synchronized (VERROU) {
                orchestrateur.reparer(type, offreId);
            }
        });
    }

    @Override
    public Map<String, Boolean> etatDesServices() {
        Map<String, Boolean> etat = new LinkedHashMap<>();
        etat.put("client-service", repond("client-service", "clients"));
        etat.put("vol-service", repond("vol-service", "vols"));
        etat.put("hotel-service", repond("hotel-service", "hotels"));
        etat.put("voiture-service", repond("voiture-service", "voitures"));
        etat.put("voyage-service", true);
        etat.put("notification-service", repond("notification-service", "notifications"));
        etat.put("paiement-soap", repondEnSoap(() -> new ClientBanque().verifier()));
        etat.put("facturation-soap", repondEnSoap(() -> facturation.verifier()));
        return etat;
    }

    // ---------- Méthodes internes ----------

    private static JsonNode lireClient(Long clientId) {
        try {
            return new AppelRest("client-service", Config.lire("service.clients", null)).get("/clients/" + clientId);
        } catch (MetierException e) {
            throw MetierException.invalide("Le client " + clientId + " n'existe pas.");
        }
    }

    private static Map<TypePrestation, Offre> lireOffres(DemandeVoyage d, Voyage v) {
        Map<TypePrestation, Offre> choix = Orchestrateur.tableauVide();
        for (TypePrestation type : TypePrestation.values()) {
            Offre offre;
            try {
                offre = Partenaire.de(type).consulter(d.offreId(type), v);
            } catch (MetierException e) {
                throw MetierException.invalide(e.getMessage());
            }
            choix.put(type, offre);
        }
        if (choix.values().stream().map(Offre::getVille).distinct().count() > 1) {
            throw MetierException.invalide("Le vol, l'hôtel et la voiture doivent être dans la même ville.");
        }
        return choix;
    }

    private static void valider(DemandeVoyage d) {
        if (d == null || d.getClientId() == null || d.getVolId() == null || d.getHotelId() == null
                || d.getVoitureId() == null) {
            throw MetierException.invalide("clientId, volId, hotelId et voitureId sont obligatoires.");
        }
        if (d.getDebut() == null || d.getFin() == null || !d.getFin().isAfter(d.getDebut())
                || d.getDebut().isBefore(LocalDate.now())) {
            throw MetierException.invalide("Les dates du voyage ne sont pas valides.");
        }
        if (d.getVoyageurs() < 1 || d.getVoyageurs() > 9) {
            throw MetierException.invalide("Le nombre de voyageurs doit être entre 1 et 9.");
        }
        if (d.getSupplementMax() != null && d.getSupplementMax().signum() < 0) {
            throw MetierException.invalide("Le supplément maximum ne peut pas être négatif.");
        }
        if (d.getNumeroCarte() == null || d.getNumeroCarte().trim().isEmpty()) {
            throw MetierException.invalide("Le numéro de carte est obligatoire.");
        }
    }

    private static boolean repond(String service, String collection) {
        try {
            new AppelRest(service, Config.lire("service." + collection, null)).get("/sante");
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean partenairesPrets() {
        return repond("vol-service", "vols") && repond("hotel-service", "hotels")
                && repond("voiture-service", "voitures");
    }

    private static boolean repondEnSoap(Runnable verification) {
        try {
            verification.run();
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }
}
