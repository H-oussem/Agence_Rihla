// Le seul fichier qui parle aux services. Chaque appel est noté pour le panneau « Coulisses ».

export const TYPES = ['VOL', 'HOTEL', 'VOITURE'];
export const SERVICES = {
  VOL: { service: 'vol-service', collection: 'vols', fermer: 'Annuler ce vol', vendre: 'Vendre les places restantes' },
  HOTEL: { service: 'hotel-service', collection: 'hotels', fermer: 'Fermer cet hôtel', vendre: 'Vendre les chambres restantes' },
  VOITURE: { service: 'voiture-service', collection: 'voitures', fermer: 'Retirer cette voiture', vendre: 'Louer les voitures restantes' },
};

const CLE_SESSIONS = 'rihla-sessions';
/** { CLIENT: { jeton, client }, AGENT: { jeton, client } } */
export const sessions = JSON.parse(sessionStorage.getItem(CLE_SESSIONS) || '{}');
const garderSessions = () => sessionStorage.setItem(CLE_SESSIONS, JSON.stringify(sessions));
export function ouvrirSession(role, session) { sessions[role] = session; garderSessions(); }
export function fermerSession(role) { delete sessions[role]; garderSessions(); }

export const requetes = [];
let surRequete = () => {};
export const ecouterRequetes = (f) => { surRequete = f; };

export class Refus extends Error {
  constructor(statut, corps) {
    super(corps?.message || 'Le service ne répond pas. Réessayez dans un instant.');
    this.statut = statut;
    this.code = corps?.code;
    this.ressource = corps?.ressource;
  }
}

async function appeler(methode, chemin, corps, { discret = false, role = null } = {}) {
  const debut = performance.now();
  let statut = 0;
  try {
    const reponse = await fetch(`/${chemin}`, {
      method: methode,
      headers: {
        ...(corps ? { 'Content-Type': 'application/json' } : {}),
        ...(sessions[role] ? { Authorization: `Bearer ${sessions[role].jeton}` } : {}),
      },
      body: corps ? JSON.stringify(corps) : undefined,
    });
    statut = reponse.status;
    const texte = await reponse.text();
    let json = null;
    try { json = texte ? JSON.parse(texte) : null; } catch { /* page HTML de Tomcat : service arrêté */ }
    if (!reponse.ok) {
      if (statut === 401 && role) fermerSession(role); // Jeton expiré : la personne devra se reconnecter
      throw new Refus(statut, json);
    }
    return json;
  } catch (erreur) {
    if (erreur instanceof Refus) throw erreur;
    throw new Refus(0, null);
  } finally {
    if (!discret) {
      requetes.unshift({ methode, chemin: `/${chemin}`, statut, duree: Math.round(performance.now() - debut) });
      requetes.length = Math.min(requetes.length, 30);
      surRequete();
    }
  }
}

const base = (type) => `${SERVICES[type].service}/api/${SERVICES[type].collection}`;
const CLIENT = { role: 'CLIENT' };
const AGENT = { role: 'AGENT' };
const criteres = (v) => new URLSearchParams({ debut: v.debut, fin: v.fin, voyageurs: v.voyageurs });

export const api = {
  offres: (type, v) => appeler('GET', `${base(type)}?${new URLSearchParams({ ville: v.ville })}&${criteres(v)}`),
  offre: (type, id) => appeler('GET', `${base(type)}/${id}`),
  /** Prix actuel d'une offre, même si elle vient d'être complète : c'est le serveur qui décidera. */
  estimation: (type, id, v) => appeler('GET', `${base(type)}/${id}?${criteres(v)}`),
  modifierOffre: (type, offre) => appeler('PUT', `${base(type)}/${offre.id}`, offre, AGENT),
  creerOffre: (type, offre) => appeler('POST', base(type), offre, AGENT),
  supprimerOffre: (type, id) => appeler('DELETE', `${base(type)}/${id}`, null, AGENT),
  toutesLesOffres: (type) => appeler('GET', base(type), null, { discret: true }),

  /** Un autre client prend tout ce qui reste, pour montrer ce qui se passe quand une offre est complète. */
  async vendreLeReste(type, id, v) {
    let vendues = 0;
    for (const voyageurs of [9, 5, 2, 1]) {
      for (let i = 0; i < 40; i++) {
        try {
          await appeler('POST', `${base(type)}/${id}/reservations`,
            { voyageId: 900000000 + Math.floor(Math.random() * 90000000), debut: v.debut, fin: v.fin, voyageurs }, AGENT);
          vendues++;
        } catch (refus) {
          if (refus.statut === 409 || refus.statut === 400) break;
          throw refus;
        }
      }
    }
    return vendues;
  },

  inscrire: ({ nom, email, telephone, motDePasse }) => appeler('POST', 'client-service/api/clients', { nom, email, telephone, motDePasse }),
  connecter: (identifiants) => appeler('POST', 'client-service/api/sessions', identifiants),

  reserver: (demande) => appeler('POST', 'voyage-service/api/voyages', demande, CLIENT),
  modifierClient: (id, d) => appeler('PUT', `client-service/api/clients/${id}`, d, CLIENT),
  /** Les e-mails de la personne connectée : le service filtre avec le jeton. */
  mesMessages: (discret) => appeler('GET', 'notification-service/api/notifications', null, { ...CLIENT, discret }),
  voyage: (id, discret) => appeler('GET', `voyage-service/api/voyages/${id}`, null, { ...CLIENT, discret }),
  voyages: () => appeler('GET', 'voyage-service/api/voyages', null, CLIENT),
  facture: (id) => appeler('GET', `voyage-service/api/voyages/${id}/facture`, null, CLIENT),
  /** Après une réparation : l'offre gardée, puis les autres équivalents. */
  equivalents: (id, prestationId) => appeler('GET', `voyage-service/api/voyages/${id}/prestations/${prestationId}/equivalents`, null, CLIENT),
  choisir: (id, prestationId, offreId) => appeler('PUT', `voyage-service/api/voyages/${id}/prestations/${prestationId}`, { offreId }, CLIENT),
  annuler: (id) => appeler('DELETE', `voyage-service/api/voyages/${id}`, null, CLIENT),

  // Le travail de l'agence
  tousLesVoyages: (discret) => appeler('GET', 'voyage-service/api/voyages', null, { ...AGENT, discret }),
  reparer: (id, supplementMax) => appeler('POST', `voyage-service/api/voyages/${id}/reparations`, { supplementMax }, AGENT),
  annulerPourClient: (id) => appeler('DELETE', `voyage-service/api/voyages/${id}`, null, AGENT),
  facturer: (id) => appeler('POST', `voyage-service/api/voyages/${id}/facture`, null, AGENT),
  // La régie
  clients: () => appeler('GET', 'client-service/api/clients', null, AGENT),
  reserverPour: (demande) => appeler('POST', 'voyage-service/api/voyages', demande, AGENT),
  coupures: () => appeler('GET', 'voyage-service/api/coupures', null, { ...AGENT, discret: true }),
  couper: (service) => appeler('PUT', `voyage-service/api/coupures/${service}`, null, AGENT),
  renouer: (service) => appeler('DELETE', `voyage-service/api/coupures/${service}`, null, AGENT),
  services: () => appeler('GET', 'voyage-service/api/services', null, { discret: true }),
  notifications: () => appeler('GET', 'notification-service/api/notifications', null, { ...AGENT, discret: true }),
};
