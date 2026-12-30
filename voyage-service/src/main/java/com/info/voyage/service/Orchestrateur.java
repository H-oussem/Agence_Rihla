package com.info.voyage.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import javax.xml.ws.soap.SOAPFaultException;

import com.info.commun.EditeurEvenements;
import com.info.commun.Evenement;
import com.info.commun.MetierException;
import com.info.voyage.banque.CarteInvalideFault;
import com.info.voyage.banque.ClientBanque;
import com.info.voyage.banque.FondsInsuffisantFault;
import com.info.voyage.banque.PaiementIncertainException;
import com.info.voyage.facturation.ClientFacturation;
import com.info.voyage.model.Etape;
import com.info.voyage.model.Etape.Resultat;
import com.info.voyage.model.Prestation;
import com.info.voyage.model.TypePrestation;
import com.info.voyage.model.Voyage;
import com.info.voyage.partenaire.Offre;
import com.info.voyage.partenaire.Partenaire;
import com.info.voyage.partenaire.ServiceIndisponibleException;

/**
 * La saga du voyage : un seul endroit connaît l'ordre des étapes et sait les défaire.
 *
 * Réserver le vol, l'hôtel et la voiture ; payer ; confirmer ; facturer. Quand une offre est refusée,
 * on cherche d'abord un remplacement. On n'annule que s'il n'y en a pas.
 */
class Orchestrateur {

    private static final Logger LOG = Logger.getLogger(Orchestrateur.class.getName());

    /** Après le paiement, l'agence accepte de payer jusqu'à 30 % de plus que l'offre perdue. */
    private static final BigDecimal PART_AGENCE = new BigDecimal("0.30");

    /** Nombre d'autres équivalents proposés au client après une réparation. */
    private static final int AUTRES_CHOIX = 2;

    private final VoyageDao dao = new VoyageDao();
    private final ClientBanque banque = new ClientBanque();
    private final ClientFacturation facturation = new ClientFacturation();

    // ---------- 1. Réserver un voyage ----------

    Voyage reserver(Voyage voyage, Map<TypePrestation, Offre> choix, String numeroCarte) {
        Voyage v = dao.creer(voyage);
        Long id = v.getId();
        dao.noter(id, "voyage-service", Resultat.OK, null, "Voyage " + v.getReference() + " créé, en attente.");
        try {
            BigDecimal supplement = v.getSupplementMax();
            for (TypePrestation type : TypePrestation.values()) {
                Offre retenue = reserverOuRemplacer(v, type, choix.get(type), supplement);
                BigDecimal ecart = retenue.getMontant().subtract(choix.get(type).getMontant());
                supplement = supplement.subtract(ecart.max(BigDecimal.ZERO));
            }
            payer(id, numeroCarte);
            confirmer(id);
        } catch (EchecVoyage e) {
            compenser(id, e.getMessage());
            throw new MetierException(e.getStatutHttp(), e.getCode(), e.getMessage(), "/api/voyages/" + id);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Échec inattendu du voyage " + v.getReference(), e);
            compenser(id, "Une erreur technique a interrompu la réservation.");
            throw new MetierException(500, "ERREUR_INTERNE",
                    "Une erreur technique a interrompu la réservation. Rien n'a été débité.", "/api/voyages/" + id);
        }
        return dao.trouver(id);
    }

    private Offre reserverOuRemplacer(Voyage v, TypePrestation type, Offre choisie, BigDecimal supplement)
            throws EchecVoyage {
        Partenaire partenaire = Partenaire.de(type);
        try {
            try {
                Long reservationId = partenaire.reserver(choisie.getId(), v);
                dao.ajouter(v.getId(), prestation(type, choisie, reservationId, null),
                        new Etape(type.getService(), Resultat.OK, type, choisie.getNom() + " réservé, "
                                + dt(choisie.getMontant()) + "."));
                return choisie;
            } catch (MetierException refus) {
                // 409 : l'offre vient de partir. On garde sa trace, puis on cherche un équivalent.
                Prestation perdue = prestation(type, choisie, null, null);
                perdue.setStatut(Prestation.Statut.REMPLACEE);
                dao.ajouter(v.getId(), perdue,
                        new Etape(type.getService(), Resultat.ECHEC, type, refus.getMessage()));
                return remplacer(v, partenaire, choisie, supplement);
            }
        } catch (ServiceIndisponibleException e) {
            dao.noter(v.getId(), type.getService(), Resultat.ECHEC, type, e.getMessage());
            throw new EchecVoyage(503, "SERVICE_INDISPONIBLE", "Le service " + type.getService()
                    + " ne répond pas. Rien n'a été débité, vous pouvez réessayer.");
        }
    }

    /** Essaie les équivalents du meilleur au moins bon, jusqu'à ce que l'un d'eux accepte. */
    private Offre remplacer(Voyage v, Partenaire partenaire, Offre perdue, BigDecimal supplement)
            throws EchecVoyage {
        TypePrestation type = partenaire.getType();
        List<Offre> equivalents = ChoixRemplacement.classer(perdue, partenaire.chercher(v), supplement);
        for (Offre o : equivalents) {
            try {
                Long reservationId = partenaire.reserver(o.getId(), v);
                dao.ajouter(v.getId(), prestation(type, o, reservationId, perdue.getNom()),
                        new Etape(type.getService(), Resultat.REMPLACEMENT, type, explication(perdue, o)));
                return o;
            } catch (MetierException refus) {
                dao.noter(v.getId(), type.getService(), Resultat.ECHEC, type, refus.getMessage());
            }
        }
        dao.noter(v.getId(), type.getService(), Resultat.ECHEC, type,
                "Aucun équivalent libre avec un supplément de " + dt(supplement) + " maximum.");
        throw new EchecVoyage(409, "AUCUN_REMPLACEMENT", perdue.getNom()
                + " n'est plus disponible et aucun équivalent ne respecte votre supplément maximum.");
    }

    private void payer(Long id, String numeroCarte) throws EchecVoyage {
        Voyage v = dao.trouver(id);
        BigDecimal total = v.getPrestations().stream().filter(Prestation::isActive)
                .map(Prestation::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
        // Écrit avant l'appel : si tout s'arrête ici, on saura au redémarrage qu'un débit est possible
        dao.modifier(id, x -> x.setPaiementIncertain(true));
        try {
            String transaction = banque.autoriser(v.getReference(), numeroCarte, total);
            dao.modifier(id, x -> {
                x.setIdTransaction(transaction);
                x.setPaiementIncertain(false);
                x.setMontantPaye(total);
                x.getEtapes().add(new Etape("paiement-soap", Resultat.OK, null,
                        "Paiement de " + dt(total) + " autorisé par la banque."));
            });
        } catch (CarteInvalideFault e) {
            throw echecPaiement(id, 409, "CARTE_INVALIDE", e.getFaultInfo().getExplication());
        } catch (FondsInsuffisantFault e) {
            throw echecPaiement(id, 409, "FONDS_INSUFFISANTS", e.getFaultInfo().getExplication());
        } catch (ServiceIndisponibleException e) {
            throw echecPaiement(id, 503, "SERVICE_INDISPONIBLE",
                    "La banque ne répond pas. Rien n'a été débité, vous pouvez réessayer.");
        } catch (PaiementIncertainException e) {
            dao.noter(id, "paiement-soap", Resultat.ECHEC, null, e.getMessage());
            throw new EchecVoyage(503, "PAIEMENT_INCERTAIN",
                    "La banque n'a pas répondu à temps. Si votre carte a été débitée, elle est remboursée.");
        } catch (SOAPFaultException e) {
            throw echecPaiement(id, 500, "PANNE_BANQUE", "La banque a rencontré une erreur technique.");
        }
    }

    private EchecVoyage echecPaiement(Long id, int statut, String code, String message) {
        dao.modifier(id, x -> {
            x.setPaiementIncertain(false); // La banque a refusé, ou n'a jamais reçu la demande
            x.getEtapes().add(new Etape("paiement-soap", Resultat.ECHEC, null, message));
        });
        return new EchecVoyage(statut, code, message);
    }

    private void confirmer(Long id) throws EchecVoyage {
        for (Prestation p : dao.trouver(id).getPrestations()) {
            if (p.isActive()) {
                try {
                    Partenaire.de(p.getType()).confirmer(p.getReservationId());
                    dao.changerStatut(id, p.getId(), Prestation.Statut.CONFIRMEE);
                } catch (MetierException | ServiceIndisponibleException e) {
                    dao.noter(id, p.getType().getService(), Resultat.ECHEC, p.getType(),
                            p.getNom() + " n'a pas pu être confirmé : " + e.getMessage());
                    throw new EchecVoyage(503, "CONFIRMATION_IMPOSSIBLE", p.getNom()
                            + " n'a pas pu être confirmé. Le paiement est remboursé.");
                }
            }
        }
        facturer(id);
        Voyage v = dao.modifier(id, x -> {
            x.setStatut(Voyage.Statut.CONFIRMEE);
            x.getEtapes().add(new Etape("voyage-service", Resultat.OK, null,
                    "Vol, hôtel et voiture confirmés. Le voyage est prêt."));
        });
        EditeurEvenements.publier(evenement("VoyageConfirme", v).avec("montant", nombre(v.getMontantPaye())));
    }

    /**
     * La facture n'est pas une raison d'annuler un voyage payé : si le service ne répond pas,
     * on le signale et un agent la fera plus tard. Renvoie false dans ce cas.
     */
    boolean facturer(Long id) {
        try {
            String numero = facturation.generer(dao.trouver(id));
            dao.modifier(id, x -> {
                x.setNumeroFacture(numero);
                x.getEtapes().add(new Etape("facturation-soap", Resultat.OK, null, "Facture " + numero + " émise."));
            });
            return true;
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Facture impossible pour le voyage " + id, e);
            dao.noter(id, "facturation-soap", Resultat.ECHEC, null,
                    "La facture n'a pas pu être émise : un agent la fera.");
            return false;
        }
    }

    // ---------- 2. Défaire ce qui a été fait ----------

    /** Compensation : l'action inverse de chaque étape réussie, dans l'ordre contraire. */
    private Voyage compenser(Long id, String motif) {
        Voyage v = dao.trouver(id);
        boolean complet = true;
        if (v.getIdTransaction() != null || v.isPaiementIncertain()) {
            try {
                boolean rembourse = banque.rembourser(v.getReference());
                dao.modifier(id, x -> {
                    x.setPaiementIncertain(false);
                    x.getEtapes().add(new Etape("paiement-soap", Resultat.COMPENSATION, null, rembourse
                            ? "Paiement remboursé." : "La banque confirme qu'aucun débit n'a eu lieu."));
                });
            } catch (RuntimeException e) {
                complet = false;
                dao.noter(id, "paiement-soap", Resultat.ECHEC, null,
                        "Remboursement impossible pour l'instant : à traiter par un conseiller.");
            }
        }
        if (v.getNumeroFacture() != null) {
            try {
                facturation.annuler(v.getNumeroFacture());
                dao.noter(id, "facturation-soap", Resultat.COMPENSATION, null,
                        "Facture " + v.getNumeroFacture() + " annulée.");
            } catch (RuntimeException e) {
                complet = false;
                dao.noter(id, "facturation-soap", Resultat.ECHEC, null,
                        "La facture n'a pas pu être annulée : à traiter par un conseiller.");
            }
        }
        List<Prestation> aLiberer = new ArrayList<>(v.getPrestations());
        Collections.reverse(aLiberer);
        for (Prestation p : aLiberer) {
            if (p.isActive()) {
                complet &= liberer(id, p);
            }
        }
        Voyage.Statut statut = complet ? Voyage.Statut.ANNULEE : Voyage.Statut.A_TRAITER;
        Voyage fini = dao.modifier(id, x -> {
            x.setStatut(statut);
            x.getEtapes().add(new Etape("voyage-service", Resultat.COMPENSATION, null, "Voyage annulé. " + motif));
        });
        EditeurEvenements.publier(evenement("VoyageAnnule", fini).avec("motif", motif));
        return fini;
    }

    private boolean liberer(Long id, Prestation p) {
        try {
            Partenaire.de(p.getType()).liberer(p.getReservationId());
            dao.changerStatut(id, p.getId(), Prestation.Statut.LIBEREE);
            dao.noter(id, p.getType().getService(), Resultat.COMPENSATION, p.getType(), p.getNom() + " libéré.");
            return true;
        } catch (RuntimeException e) {
            // Une réservation en attente expire seule ; une réservation confirmée demande un conseiller
            boolean expire = p.getStatut() == Prestation.Statut.RESERVEE;
            dao.noter(id, p.getType().getService(), Resultat.ECHEC, p.getType(), p.getNom()
                    + (expire ? " n'a pas pu être libéré : la réservation expirera dans 15 minutes."
                            : " n'a pas pu être libéré : à traiter par un conseiller."));
            return expire;
        }
    }

    Voyage annuler(Long id) {
        return compenser(id, "Annulation demandée par le client.");
    }

    /** Le service s'est arrêté au milieu de ces réservations : on les défait au redémarrage. */
    void reprendre(LocalDateTime avant) {
        for (Long id : dao.interrompus(avant)) {
            LOG.info("Reprise du voyage interrompu " + id);
            compenser(id, "La réservation a été interrompue par une panne.");
        }
    }

    // ---------- 3. Réparer un voyage déjà vendu ----------

    /** Une offre vient de fermer : on répare tous les voyages confirmés qui l'utilisent. */
    void reparer(TypePrestation type, Long offreId) {
        for (Long id : dao.touches(type, offreId)) {
            try {
                reparerUnVoyage(id, type, offreId);
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, "Réparation impossible du voyage " + id, e);
                confierAUnConseiller(id, type, "l'offre réservée");
            }
        }
    }

    private void reparerUnVoyage(Long id, TypePrestation type, Long offreId) {
        Voyage v = dao.trouver(id);
        Prestation cassee = v.getPrestations().stream()
                .filter(p -> p.isActive() && p.getType() == type && p.getOffreId().equals(offreId))
                .findFirst().get();
        dao.changerStatut(id, cassee.getId(), Prestation.Statut.REMPLACEE);
        dao.noter(id, type.getService(), Resultat.ECHEC, type, cassee.getNom() + " n'est plus disponible.");

        boolean repare = false;
        try {
            Offre perdue = Partenaire.de(type).consulter(offreId, v);
            repare = remplacerApresPaiement(v, cassee, perdue, plafondAgence(perdue));
        } finally {
            libererAncienne(cassee);
        }
        if (!repare) {
            confierAUnConseiller(id, type, cassee.getNom());
        }
    }

    /** L'offre est fermée : si le partenaire ne répond pas, garder l'ancienne réservation ne gêne personne. */
    private static void libererAncienne(Prestation cassee) {
        libererSansBruit(Partenaire.de(cassee.getType()), cassee.getReservationId(), cassee.getNom());
    }

    /** Réserve et confirme un équivalent. L'agence paie la différence. Renvoie false s'il n'y en a pas. */
    private boolean remplacerApresPaiement(Voyage v, Prestation cassee, Offre perdue, BigDecimal plafond) {
        Long id = v.getId();
        TypePrestation type = cassee.getType();
        Partenaire partenaire = Partenaire.de(type);
        Offre nouvelle;
        try {
            nouvelle = remplacer(v, partenaire, perdue, plafond);
        } catch (EchecVoyage e) {
            return false;
        }
        Prestation remplacante = dao.trouver(id).getPrestations().stream()
                .filter(p -> p.isActive() && p.getType() == type).findFirst().get();
        partenaire.confirmer(remplacante.getReservationId());
        dao.changerStatut(id, remplacante.getId(), Prestation.Statut.CONFIRMEE);

        BigDecimal ecart = nouvelle.getMontant().subtract(cassee.getMontant()).max(BigDecimal.ZERO);
        Voyage repare = dao.modifier(id, x -> {
            x.setStatut(Voyage.Statut.CONFIRMEE);
            x.setPriseEnCharge(x.getPriseEnCharge().add(ecart));
            x.getPrestations().stream().filter(p -> p.getId().equals(remplacante.getId()))
                    .forEach(p -> p.setChoixOuvert(true));
            x.getEtapes().add(new Etape("voyage-service", Resultat.OK, type, ecart.signum() == 0
                    ? "Voyage réparé, sans rien changer au prix payé."
                    : "Voyage réparé. L'agence prend en charge " + dt(ecart) + "."));
        });
        EditeurEvenements.publier(evenement("VoyageRepare", repare)
                .avec("ancien", cassee.getNom()).avec("nouveau", nouvelle.getNom()));
        return true;
    }

    /** Un agent relance la réparation d'un voyage A_TRAITER, avec le plafond qu'il décide. */
    boolean reparerALaMain(Long id, BigDecimal plafond) {
        Voyage v = dao.trouver(id);
        Prestation cassee = manquante(v);
        if (cassee == null) {
            throw MetierException.conflit("RIEN_A_REPARER",
                    "Il ne manque ni vol, ni hôtel, ni voiture. Annulez le voyage pour terminer le remboursement.");
        }
        try {
            Offre perdue = Partenaire.de(cassee.getType()).consulter(cassee.getOffreId(), v);
            return remplacerApresPaiement(v, cassee, perdue, plafond);
        } catch (ServiceIndisponibleException e) {
            throw new MetierException(503, "SERVICE_INDISPONIBLE", e.getMessage(), null);
        }
    }

    /** L'élément perdu et jamais remplacé, ou null si l'annulation avait déjà commencé. */
    private static Prestation manquante(Voyage v) {
        Prestation perdue = null;
        for (TypePrestation type : TypePrestation.values()) {
            Prestation derniere = null;
            for (Prestation p : v.getPrestations()) {
                if (p.getType() == type) {
                    derniere = p;
                }
            }
            if (derniere == null || derniere.getStatut() == Prestation.Statut.LIBEREE) {
                return null;
            }
            if (derniere.getStatut() == Prestation.Statut.REMPLACEE) {
                perdue = derniere;
            }
        }
        return perdue;
    }

    private void confierAUnConseiller(Long id, TypePrestation type, String perdu) {
        Voyage v = dao.modifier(id, x -> {
            x.setStatut(Voyage.Statut.A_TRAITER);
            x.getEtapes().add(new Etape("voyage-service", Resultat.ECHEC, type,
                    "Réparation automatique impossible : un conseiller prend le relais."));
        });
        EditeurEvenements.publier(evenement("VoyageATraiter", v).avec("ancien", perdu));
    }

    // ---------- 4. Laisser le client préférer un autre équivalent ----------

    /** L'offre gardée pour le client, puis les meilleurs autres équivalents encore libres. */
    List<Offre> equivalents(Long id, Long prestationId) {
        Voyage v = dao.trouver(id);
        Prestation gardee = aChoisir(v, prestationId);
        Partenaire partenaire = Partenaire.de(gardee.getType());
        Offre perdue = partenaire.consulter(perdueAvant(v, gardee).getOffreId(), v);
        List<Offre> offres = ChoixRemplacement.classer(perdue, partenaire.chercher(v), plafondAgence(perdue))
                .stream().filter(o -> !o.getId().equals(gardee.getOffreId())).limit(AUTRES_CHOIX)
                .collect(Collectors.toList());
        offres.add(0, partenaire.consulter(gardee.getOffreId(), v));
        return offres;
    }

    /**
     * Le client garde le remplacement, ou en préfère un autre. La nouvelle offre est réservée et confirmée
     * avant de rendre l'ancienne : si quelque chose échoue, le voyage reste complet.
     */
    void choisir(Long id, Long prestationId, Long offreId) {
        Voyage v = dao.trouver(id);
        Prestation gardee = aChoisir(v, prestationId);
        if (gardee.getOffreId().equals(offreId)) {
            dao.modifier(id, x -> {
                fermerLeChoix(x, prestationId);
                x.getEtapes().add(new Etape("voyage-service", Resultat.OK, null,
                        "Le client garde " + gardee.getNom() + "."));
            });
            return;
        }
        Offre nouvelle = equivalents(id, prestationId).stream().filter(o -> o.getId().equals(offreId)).findFirst()
                .orElseThrow(() -> MetierException.conflit("OFFRE_NON_PROPOSEE",
                        "Cette offre n'est plus proposée. Votre voyage n'a pas changé."));
        TypePrestation type = gardee.getType();
        Partenaire partenaire = Partenaire.de(type);
        Long reservationId = partenaire.reserver(offreId, v);
        try {
            partenaire.confirmer(reservationId);
        } catch (RuntimeException e) {
            libererSansBruit(partenaire, reservationId, nouvelle.getNom());
            throw e;
        }

        BigDecimal prixPerdu = perdueAvant(v, gardee).getMontant();
        BigDecimal avant = gardee.getMontant().subtract(prixPerdu).max(BigDecimal.ZERO);
        BigDecimal apres = nouvelle.getMontant().subtract(prixPerdu).max(BigDecimal.ZERO);
        Prestation choisie = prestation(type, nouvelle, reservationId, gardee.getRemplace());
        choisie.setStatut(Prestation.Statut.CONFIRMEE);
        Voyage change = dao.modifier(id, x -> {
            fermerLeChoix(x, prestationId);
            x.getPrestations().stream().filter(p -> p.getId().equals(prestationId))
                    .forEach(p -> p.setStatut(Prestation.Statut.LIBEREE));
            x.getPrestations().add(choisie);
            x.setPriseEnCharge(x.getPriseEnCharge().subtract(avant).add(apres));
            x.getEtapes().add(new Etape(type.getService(), Resultat.REMPLACEMENT, type, "Le client préfère "
                    + nouvelle.getNom() + " à " + gardee.getNom() + " : " + nouvelle.getDetail() + "."));
        });
        if (!libererSansBruit(partenaire, gardee.getReservationId(), gardee.getNom())) {
            dao.noter(id, type.getService(), Resultat.ECHEC, type,
                    gardee.getNom() + " n'a pas pu être libéré : à traiter par un conseiller.");
        }
        EditeurEvenements.publier(evenement("VoyageModifie", change)
                .avec("ancien", gardee.getNom()).avec("nouveau", nouvelle.getNom()));
    }

    private static Prestation aChoisir(Voyage v, Long prestationId) {
        Prestation p = v.getPrestations().stream().filter(x -> x.getId().equals(prestationId)).findFirst()
                .orElseThrow(() -> MetierException.introuvable("Cette prestation n'existe pas dans ce voyage."));
        if (v.getStatut() != Voyage.Statut.CONFIRMEE || !p.isActive() || !p.isChoixOuvert()
                || !v.getDebut().isAfter(LocalDate.now())) {
            throw MetierException.conflit("CHOIX_FERME", "Il n'y a plus de choix à faire pour cette prestation.");
        }
        return p;
    }

    /** L'offre tombée que cette prestation a remplacée. */
    private static Prestation perdueAvant(Voyage v, Prestation gardee) {
        Prestation perdue = null;
        for (Prestation p : v.getPrestations()) {
            if (p.getType() == gardee.getType() && p.getStatut() == Prestation.Statut.REMPLACEE) {
                perdue = p;
            }
        }
        return perdue;
    }

    private static void fermerLeChoix(Voyage v, Long prestationId) {
        v.getPrestations().stream().filter(p -> p.getId().equals(prestationId)).forEach(p -> p.setChoixOuvert(false));
    }

    private static BigDecimal plafondAgence(Offre perdue) {
        return perdue.getMontant().multiply(PART_AGENCE).setScale(3, RoundingMode.HALF_UP);
    }

    private static boolean libererSansBruit(Partenaire partenaire, Long reservationId, String nom) {
        try {
            partenaire.liberer(reservationId);
            return true;
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Réservation non libérée : " + nom, e);
            return false;
        }
    }

    // ---------- Petits outils ----------

    private static Prestation prestation(TypePrestation type, Offre o, Long reservationId, String remplace) {
        Prestation p = new Prestation();
        p.setType(type);
        p.setOffreId(o.getId());
        p.setReservationId(reservationId);
        p.setNom(o.getNom());
        p.setDetail(o.getDetail());
        p.setMontant(o.getMontant());
        p.setStatut(Prestation.Statut.RESERVEE);
        p.setRemplace(remplace);
        return p;
    }

    private static String explication(Offre perdue, Offre nouvelle) {
        int ecart = nouvelle.getMontant().compareTo(perdue.getMontant());
        BigDecimal difference = nouvelle.getMontant().subtract(perdue.getMontant()).abs();
        String prix = ecart == 0 ? "au même prix" : dt(difference) + (ecart > 0 ? " de plus" : " de moins");
        return nouvelle.getNom() + " remplace " + perdue.getNom() + " : " + nouvelle.getDetail() + ", " + prix + ".";
    }

    private static Evenement evenement(String nom, Voyage v) {
        return new Evenement(nom).avec("voyageId", v.getId()).avec("reference", v.getReference())
                .avec("clientNom", v.getClientNom()).avec("clientEmail", v.getClientEmail())
                .avec("destination", v.getDestination());
    }

    private static String nombre(BigDecimal montant) {
        return montant.stripTrailingZeros().toPlainString();
    }

    private static String dt(BigDecimal montant) {
        return nombre(montant) + " DT";
    }

    static Map<TypePrestation, Offre> tableauVide() {
        return new EnumMap<>(TypePrestation.class);
    }
}
