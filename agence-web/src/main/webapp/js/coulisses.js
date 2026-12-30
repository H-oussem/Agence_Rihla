// Le panneau de démonstration : il casse des choses pour montrer comment le voyage se répare.

import { api, requetes, ecouterRequetes, sessions, TYPES, SERVICES } from './api.js';
import { formulaireCompte } from './compte.js';
import { e, annoncer } from './outils.js';

const panneau = document.getElementById('coulisses');
const bouton = document.getElementById('ouvrir-coulisses');
let contexte = null; let minuterie = 0; let message = '';

/** Les écrans disent ici quelles offres sont à l'écran, et comment se rafraîchir. */
export function definirContexte(c) {
  contexte = c;
  message = '';
  if (!panneau.hidden) dessinerCasse();
}

const statutRequete = (s) => (s === 0 || s >= 500 ? 'grave' : s >= 400 ? 'refus' : 'bon');

function dessinerRequetes() {
  const liste = panneau.querySelector('#requetes');
  if (!liste) return;
  liste.innerHTML = requetes.length
    ? requetes.slice(0, 14).map((r) => `<li><b class="${statutRequete(r.statut)}">${r.statut || 'aucune'}</b><span><strong>${r.methode}</strong> ${e(decodeURIComponent(r.chemin.split('?')[0]))}</span><time>${r.duree} ms</time></li>`).join('')
    : '<li class="vide">Les appels de l\'interface s\'affichent ici.</li>';
}

function dessinerCasse() {
  const zone = panneau.querySelector('#casse');
  if (!sessions.AGENT) {
    zone.innerHTML = '<p>Fermer une offre est réservé aux agents : le service répond 401 sans jeton, et 403 avec celui d\'un client.</p><div id="acces"></div>';
    formulaireCompte(zone.querySelector('#acces'), 'AGENT', () => { dessinerCasse(); rafraichir(); });
    return;
  }
  const lignes = contexte ? TYPES.filter((t) => contexte.offres[t]).map((type) => {
    const o = contexte.offres[type];
    return `<li><strong>${e(o.nom)}</strong><div>
      ${contexte.avantPaiement ? `<button type="button" data-geste="vendre" data-type="${type}">${SERVICES[type].vendre}</button>` : ''}
      <button type="button" data-geste="fermer" data-type="${type}">${SERVICES[type].fermer}</button></div></li>`;
  }).join('') : '';
  zone.innerHTML = `${lignes ? `<p>${contexte.avantPaiement
    ? 'Un autre client passe avant vous, ou l\'offre ferme. Payez ensuite pour voir le remplacement.'
    : 'L\'offre ferme alors que le voyage est déjà payé. Le voyage affiché se répare seul.'}</p><ul class="cassables">${lignes}</ul>`
    : '<p>Choisissez des offres ou ouvrez un voyage : vous pourrez les faire tomber d\'ici.</p>'}
    <p class="retour" role="status">${e(message)}</p>
    <button type="button" class="discret" data-geste="rouvrir">Rouvrir toutes les offres fermées</button>`;
}

/** Rouvre tout ce qui a été fermé pendant la démonstration. Renvoie le nombre d'offres rouvertes. */
export async function rouvrirTout() {
  let n = 0;
  for (const t of TYPES) {
    for (const o of await api.toutesLesOffres(t)) {
      if (!o.ouvert) { await api.modifierOffre(t, { ...o, ouvert: true }); n++; }
    }
  }
  return n;
}

async function geste(cible) {
  const { geste: action, type } = cible.dataset;
  const offre = type && contexte?.offres[type];
  const laisse = contexte;
  cible.disabled = true;
  try {
    if (action === 'vendre') {
      await api.vendreLeReste(type, offre.id, contexte);
      message = `${offre.nom} est complet pour ces dates pendant 15 minutes.`;
    } else if (action === 'fermer') {
      await api.modifierOffre(type, { ...(await api.offre(type, offre.id)), ouvert: false });
      message = `${offre.nom} vient de fermer.`;
    } else {
      const n = await rouvrirTout();
      message = n ? `${n} offre${n > 1 ? 's' : ''} de nouveau ouverte${n > 1 ? 's' : ''}.` : 'Toutes les offres sont déjà ouvertes.';
    }
    laisse?.apres?.(action, type);
  } catch (refus) {
    message = refus.message;
  }
  annoncer(message);
  if (!panneau.hidden) dessinerCasse();
}

async function rafraichir() {
  const [services, mails] = await Promise.allSettled([api.services(), sessions.AGENT ? api.notifications() : null]);
  if (panneau.hidden) return;
  const etat = services.value || {};
  panneau.querySelector('#etat-services').innerHTML = Object.keys(etat).length
    ? Object.entries(etat).map(([nom, ok]) => `<li class="${ok ? 'marche' : 'arret'}"><span>${nom}</span><b>${ok ? 'répond' : 'arrêté'}</b></li>`).join('')
    : '<li class="arret"><span>voyage-service</span><b>arrêté</b></li>';
  if (!sessions.AGENT) { panneau.querySelector('#mails').innerHTML = '<li class="vide">Entrez comme agent pour les lire.</li>'; return; }
  const liste = mails.value || [];
  panneau.querySelector('#mails').innerHTML = liste.length
    ? liste.slice(0, 5).map((m) => `<li><strong>${e(m.sujet)}</strong><p>${e(m.message).replace(/\n/g, '<br>')}</p><small>à ${e(m.destinataire)}</small></li>`).join('')
    : `<li class="vide">${mails.value ? 'Aucun e-mail pour le moment.' : 'notification-service est arrêté. Les réservations continuent sans lui.'}</li>`;
}

export function fermerCoulisses() {
  panneau.hidden = true;
  document.body.classList.remove('avec-coulisses');
  bouton.setAttribute('aria-expanded', 'false');
  clearInterval(minuterie);
}

function ouvrir() {
  panneau.hidden = false;
  document.body.classList.add('avec-coulisses');
  bouton.setAttribute('aria-expanded', 'true');
  panneau.innerHTML = `<div class="tete"><h2>Coulisses</h2><button type="button" id="fermer-coulisses">Fermer</button></div>
    <section><h3>Faire tomber une offre</h3><div id="casse"></div></section>
    <p class="vers-agence"><a href="#/agence">Ouvrir l'espace agence</a> ou <a href="#/regie">la régie</a></p>
    <section><h3>Services</h3><ul id="etat-services" class="services"></ul></section>
    <section><h3>Requêtes REST de cette page</h3><ol id="requetes" class="requetes"></ol></section>
    <section><h3>E-mails envoyés</h3><ul id="mails" class="mails"></ul></section>`;
  dessinerCasse(); dessinerRequetes(); rafraichir();
  clearInterval(minuterie);
  minuterie = setInterval(rafraichir, 3000);
  panneau.querySelector('#fermer-coulisses').focus();
}

export function installerCoulisses() {
  bouton.addEventListener('click', () => (panneau.hidden ? ouvrir() : fermerCoulisses()));
  panneau.addEventListener('click', (ev) => {
    if (ev.target.id === 'fermer-coulisses') { fermerCoulisses(); bouton.focus(); }
    if (ev.target.dataset.geste) geste(ev.target);
  });
  panneau.addEventListener('keydown', (ev) => { if (ev.key === 'Escape') { fermerCoulisses(); bouton.focus(); } });
  ecouterRequetes(dessinerRequetes);
}
