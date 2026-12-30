// L'espace du client : ses messages, son profil et son passeport.

import { api, sessions, ouvrirSession } from './api.js';
import { demanderCompte } from './ecrans.js';
import { definirContexte } from './coulisses.js';
import { afficherCompte } from './compte.js';
import { VILLES, icone, timbre } from './dessins.js';
import { e, dt, pluriel, annoncer } from './outils.js';

const lien = (ici, cle, adresse, nom) => `<a href="${adresse}" ${ici === cle ? 'aria-current="page"' : ''}>${nom}</a>`;
export const ongletsClient = (ici) => `<nav class="onglets" aria-label="Mon espace">${lien(ici, 'voyages', '#/mes-voyages', 'Voyages')}${lien(ici, 'messages', '#/messages', 'Messages <span class="nouveaux"></span>')}${lien(ici, 'compte', '#/compte', 'Profil et passeport')}</nav>`;

// ---------- Les messages non lus ----------

const cleLus = () => `rihla-lus-${sessions.CLIENT?.client.id}`;
const dernierLu = () => Number(localStorage.getItem(cleLus()) || 0);

/** Met à jour le nombre de messages non lus, dans l'en-tête et dans l'onglet. */
export async function compterMessages(liste) {
  let n = 0;
  if (sessions.CLIENT) {
    try { n = (liste || await api.mesMessages(true)).filter((m) => m.id > dernierLu()).length; } catch { /* notification-service arrêté : pas de compteur */ }
  }
  document.querySelectorAll('.nouveaux').forEach((s) => { s.innerHTML = n ? `<b>${n}</b><span class="invisible"> ${n > 1 ? 'nouveaux messages' : 'nouveau message'}</span>` : ''; });
}

const GENRES = { VoyageConfirme: ['VOYAGE', 'ok'], VoyageRepare: ['VOYAGE', 'change'], VoyageModifie: ['VOYAGE', 'change'], VoyageAnnule: ['MAIL', 'fin'], VoyageATraiter: ['CLIENT', 'alerte'] };
const quand = (m) => new Date(m).toLocaleString('fr-FR', { day: 'numeric', month: 'long', hour: '2-digit', minute: '2-digit' });

export async function messages(main) {
  definirContexte(null);
  if (!sessions.CLIENT) { demanderCompte(main, 'Lisez vos messages', 'Connectez-vous pour retrouver ce que l\'agence vous a écrit.', () => messages(main)); return; }
  main.innerHTML = `<div class="page">${ongletsClient('messages')}<h1>Vos messages</h1><div id="boite" aria-live="polite"><p class="attente">Lecture des messages.</p></div></div>`;
  const boite = main.querySelector('#boite');
  try {
    const [liste, voyages] = await Promise.all([api.mesMessages(), api.voyages().catch(() => [])]);
    if (!boite.isConnected) return;
    const lu = dernierLu();
    boite.innerHTML = liste.length ? `<ul class="courrier">${liste.map((m) => {
      const ref = m.sujet.match(/RH-[0-9A-F]+/)?.[0]; const v = voyages.find((x) => x.reference === ref);
      const [dessin, ton] = GENRES[m.evenement] || ['MAIL', 'ok'];
      return `<li class="${ton} ${m.id > lu ? 'neuf' : ''}"><span class="cachet">${icone(dessin)}</span><div><h2>${e(m.sujet.replace(/ \(RH-[0-9A-F]+\)/, ''))}${m.id > lu ? ' <em>nouveau</em>' : ''}</h2><p>${e(m.message).replace(/\n/g, '<br>')}</p>
        <small>${quand(m.envoyeeLe)}${ref ? `, ${ref}` : ''}</small>${v ? `<a href="#/voyages/${v.id}">Ouvrir ce voyage</a>` : ''}</div></li>`;
    }).join('')}</ul>` : '<p class="vide">Aucun message. Vous en recevrez un dès votre première réservation.</p>';
    if (liste.length) localStorage.setItem(cleLus(), Math.max(...liste.map((m) => m.id)));
    compterMessages(liste);
  } catch (refus) {
    if (refus.statut === 401) { afficherCompte(); messages(main); return; }
    boite.innerHTML = '<p class="erreur">Les messages sont indisponibles pour le moment. Vos voyages ne changent pas.</p>';
  }
}

// ---------- Profil et passeport ----------

export async function compte(main) {
  definirContexte(null);
  if (!sessions.CLIENT) { demanderCompte(main, 'Ouvrez votre passeport', 'Connectez-vous, ou créez votre compte.', () => compte(main)); return; }
  const c = sessions.CLIENT.client;
  main.innerHTML = `<div class="page">${ongletsClient('compte')}<h1>${e(c.nom)}</h1>
    <section class="passeport"><div class="titre-ligne"><h2>Votre passeport Rihla</h2></div><p id="bilan"></p><ul class="visas"></ul></section>
    <section class="profil"><h2>Vos informations</h2><form class="compte" novalidate>
      <label>Nom complet<input name="nom" autocomplete="name" value="${e(c.nom)}" required></label>
      <label>E-mail<input value="${e(c.email)}" disabled><small>Il sert d'identifiant et reçoit vos confirmations.</small></label>
      <label>Téléphone<input name="telephone" type="tel" autocomplete="tel" value="${e(c.telephone)}"></label>
      <label>Nouveau mot de passe<input name="motDePasse" type="password" autocomplete="new-password" minlength="8"><small>Laissez vide pour garder l'actuel.</small></label>
      <p class="erreur" role="alert"></p><p class="nouvelle" role="status"></p><button class="principal">Enregistrer</button></form></section></div>`;
  compterMessages();
  const form = main.querySelector('form');
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const erreur = form.querySelector('.erreur'); const nouvelle = form.querySelector('.nouvelle'); const bouton = form.querySelector('button');
    const mdp = form.motDePasse.value;
    nouvelle.textContent = '';
    erreur.textContent = !form.nom.value.trim() ? 'Indiquez votre nom.' : mdp && mdp.length < 8 ? 'Le mot de passe a au moins 8 caractères.' : '';
    if (erreur.textContent) return;
    bouton.disabled = true;
    try {
      const client = await api.modifierClient(c.id, { nom: form.nom.value.trim(), email: c.email, telephone: form.telephone.value.trim(), ...(mdp ? { motDePasse: mdp } : {}) });
      ouvrirSession('CLIENT', { ...sessions.CLIENT, client });
      afficherCompte(); compterMessages();
      main.querySelector('h1').textContent = client.nom; form.motDePasse.value = '';
      nouvelle.textContent = 'Vos informations sont enregistrées.'; annoncer(nouvelle.textContent);
    } catch (refus) {
      if (refus.statut === 401) { afficherCompte(); compte(main); return; }
      erreur.textContent = refus.message;
    }
    bouton.disabled = false;
  });

  try {
    const prets = (await api.voyages()).filter((v) => v.statut === 'CONFIRMEE');
    if (!form.isConnected) return;
    const villes = new Set(prets.map((v) => v.destination)); const offert = prets.reduce((s, v) => s + v.priseEnCharge, 0);
    main.querySelector('#bilan').textContent = prets.length ? `${pluriel(villes.size, 'ville')} sur ${Object.keys(VILLES).length}, ${pluriel(prets.length, 'voyage')}.${offert ? ` L'agence a payé ${dt(offert)} à votre place pour réparer vos voyages.` : ''}` : 'Chaque voyage confirmé ajoute un tampon.';
    main.querySelector('.visas').innerHTML = Object.keys(VILLES).map((ville, i) => {
      const v = prets.find((x) => x.destination === ville);
      return `<li class="${v ? 'tamponne' : ''}" style="--i:${i}">${v ? `<a href="#/voyages/${v.id}" aria-label="${ville}, ouvrir le voyage">${timbre(ville, v.debut)}</a>` : `<a href="#/destinations/${encodeURIComponent(ville)}" aria-label="${ville}, à découvrir">${timbre(ville, null)}</a>`}</li>`;
    }).join('');
  } catch { main.querySelector('#bilan').textContent = 'Vos tampons sont indisponibles pour le moment.'; }
}
