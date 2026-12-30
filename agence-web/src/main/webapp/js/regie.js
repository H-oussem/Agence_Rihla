// La régie : un métier à tisser. Chaque service est un fil de chaîne ; chaque étape du journal
// d'un voyage est un rang tissé entre voyage-service et le service appelé.
// C'est un diagramme de séquence qui se dessine pendant que le voyage se réserve.

import { api, sessions, TYPES, SERVICES } from './api.js';
import { formulaireCompte } from './compte.js';
import { definirContexte, fermerCoulisses, rouvrirTout } from './coulisses.js';
import { VILLES, icone } from './dessins.js';
import { tuile } from './fil.js';
import { e, dt, dansJours, heure, attendre, calme, annoncer } from './outils.js';

const FILS = [
  { service: 'client-service', nom: 'Clients', icone: 'CLIENT', liaison: true },
  { service: 'vol-service', nom: 'Vols', icone: 'VOL', type: 'VOL', liaison: true },
  { service: 'hotel-service', nom: 'Hôtels', icone: 'HOTEL', type: 'HOTEL', liaison: true },
  { service: 'voiture-service', nom: 'Voitures', icone: 'VOITURE', type: 'VOITURE', liaison: true },
  { service: 'voyage-service', nom: 'Voyage', icone: 'VOYAGE' },
  { service: 'paiement-soap', nom: 'Banque', icone: 'BANQUE', liaison: true },
  { service: 'facturation-soap', nom: 'Factures', icone: 'FACTURE', liaison: true },
  { service: 'notification-service', nom: 'E-mails', icone: 'MAIL' },
];
const CENTRE = 4;
const place = (i) => ((i + 0.5) / FILS.length) * 100;
const RETIRER = { VOL: 'Annuler', HOTEL: 'Fermer', VOITURE: 'Retirer' };
const STATUTS = { EN_ATTENTE: 'en préparation', CONFIRMEE: 'prêt', ANNULEE: 'annulé', A_TRAITER: 'attend un conseiller' };
const LAINES = { ok: ['#5E9BEE', '#3673CF'], echec: ['#EE6FA9', '#C2306F'], remplacement: ['#F7C64A', '#DB9A12'], compensation: ['#9DB0CF', '#7489AE'] };

const VILLE_INITIALE = 'Istanbul';
const nomOffre = (type, o) => (type === 'VOL' ? `${o.compagnie} ${o.numero}` : type === 'HOTEL' ? o.nom : o.modele);

/** Les laines : un chevron de kilim par résultat, réutilisé par tous les rangs. */
const motifs = () => `<svg class="reserve" aria-hidden="true"><defs>${Object.entries(LAINES).map(([nom, [clair, fonce]]) => `
  <pattern id="laine-${nom}" width="16" height="16" patternUnits="userSpaceOnUse"><rect width="16" height="16" fill="${clair}"/><path d="M-2 10L8 0 18 10V16L8 6-2 16Z" fill="${fonce}"/></pattern>
  <pattern id="lisiere-${nom}" width="28" height="30" patternUnits="userSpaceOnUse"><path d="M0 30L14 6 28 30Z" fill="${clair}"/><path d="M8 30L14 19 20 30Z" fill="${fonce}"/><path d="M-6 0L0 9 6 0ZM22 0L28 9 34 0Z" fill="${fonce}"/></pattern>`).join('')}</defs></svg>`;

/** Le losange à gradins des tapis, plein quand l'étape a réussi, ouvert quand elle a été défaite. */
const losange = (r) => `<svg class="losange" viewBox="-24 -24 48 48" aria-hidden="true"><path class="fond" d="M-4-22H4V-16H10V-10H16V-4H22V4H16V10H10V16H4V22H-4V16H-10V10H-16V4H-22V-4H-16V-10H-10V-16H-4Z"/>${{
  ok: '<path class="coeur" d="M-4-8H4V-4H8V4H4V8H-4V4H-8V-4H-4Z"/>',
  echec: '<path class="coeur" d="M-9-5L-5-9 0-4 5-9 9-5 4 0 9 5 5 9 0 4-5 9-9 5-4 0Z"/>',
  remplacement: '<path class="noue" d="M-12 1C-6-11 9-11 8-1S-6 9-6 0 6-7 13 2"/>',
  compensation: '<path class="coeur" d="M-9 0L1-8V-3H9V3H1V8Z"/>',
}[r]}</svg>`;

function rang(x, anime) {
  const r = x.resultat.toLowerCase();
  const i = FILS.findIndex((f) => f.service === x.service);
  let tissu;
  if (i === CENTRE) {
    tissu = `<svg class="lisiere"><rect width="100%" height="30" fill="url(#lisiere-${r})"/></svg>`;
  } else {
    const a = place(CENTRE); const b = place(i); const vers = b < a ? 'gauche' : 'droite';
    const rompu = r === 'echec' ? '<path class="effiloche" d="M0 7q-12 -9 -20 -6M0 9q-14 2 -24 -1M0 11q-10 8 -21 8"/>' : '';
    tissu = `<span class="passee ${vers} ${r}" style="left:${Math.min(a, b)}%;width:${Math.abs(b - a)}%"><svg class="laine"><rect width="100%" height="18" fill="url(#laine-${r})"/></svg>
        ${rompu ? `<svg class="bouts" viewBox="-26 0 26 20">${rompu}</svg>` : ''}<i class="navette"></i></span>
      <span class="noeud-tissu depart" style="left:${a}%"></span><span class="noeud-tissu ${r}" style="left:${b}%">${losange(r)}</span>`;
  }
  return `<li class="rang ${r} ${anime ? 'neuf' : ''}"><div class="tissu" aria-hidden="true">${tissu}</div><div class="legende"><p>${e(x.message)}</p><small>${e(x.service)}, ${heure(x.moment)}</small></div></li>`;
}

export async function regie(main) {
  definirContexte(null); fermerCoulisses();
  document.body.classList.add('nuit');
  const sortir = () => document.body.classList.remove('nuit');
  if (!sessions.AGENT) {
    main.innerHTML = '<div class="page etroite"><h1>Régie</h1><p class="chapeau">Ici, un agent casse des services et regarde le voyage se réparer.</p><div id="formulaire"></div></div>';
    formulaireCompte(main.querySelector('#formulaire'), 'AGENT', () => regie(main));
    return sortir;
  }

  main.innerHTML = `<div class="page regie">${motifs()}
    <header class="regie-tete"><div><h1>Chaque voyage tisse son étoffe</h1>
      <p class="chapeau">Un fil par service, un rang par appel. Cassez, puis regardez le voyage se réparer.</p></div>
      <div class="lancement"><label>Destination<select id="ville">${Object.keys(VILLES).map((v) => `<option ${v === VILLE_INITIALE ? 'selected' : ''}>${v}</option>`).join('')}</select></label>
      <button type="button" class="secondaire" id="preparer">Préparer</button><button type="button" class="principal" id="lancer">Lancer un voyage</button></div></header>
    <div class="suivi-ligne"><p id="suivi" role="status"></p><button type="button" class="lien" id="remettre">Tout remettre en état</button></div>
    <div class="defile"><div class="metier"><ol class="tetes"></ol>
      <div class="chaines" aria-hidden="true">${FILS.map((f, i) => `<span class="chaine" data-service="${f.service}" style="left:${place(i)}%"><i class="haut"></i><i class="pan"></i><svg viewBox="-12 0 24 26"><path d="M0 0V9q-1 8-7 14M0 9q0 9 1 16M0 9q2 7 8 12"/></svg></span>`).join('')}</div>
      <ol class="etoffe"></ol></div></div></div>`;
  const $ = (s) => main.querySelector(s);
  const etoffe = $('.etoffe'); const suivi = $('#suivi');

  let vivant = true; let voyage = null; let preparation = null; let coupees = new Set(); let sante = {};
  let tisses = 0; let courriels = new Set(); let file = []; let tissage = false; let lecture = false;
  let dernierId = 0; let clientId = null; let occupe = false; let connues = new Map(); let enPanne = false;

  const sessionFinie = (refus) => { if (refus.statut === 401 && vivant) { arreter(); regie(main); return true; } return false; };
  const dire = (texte, grave = false) => { suivi.innerHTML = texte; suivi.classList.toggle('erreur', grave); };

  // ---------- Les têtes de fils et leurs commandes ----------

  const offresVisibles = () => {
    if (preparation) return preparation.offres;
    if (voyage?.statut !== 'CONFIRMEE') return {};
    return Object.fromEntries(voyage.prestations.filter((p) => p.active).map((p) => [p.type, { id: p.offreId, nom: p.nom }]));
  };

  const dessinerTetes = () => {
    const offres = offresVisibles();
    const actif = document.activeElement?.dataset?.cle;
    const html = FILS.map((f) => {
      const coupe = coupees.has(f.service); const arrete = !coupe && sante[f.service] === false;
      const o = f.type && offres[f.type]; const fermee = o && connues.get(`${f.type}${o.id}`) === false;
      return `<li class="${coupe ? 'coupe' : arrete ? 'arret' : ''} ${f.service === 'voyage-service' ? 'maitre' : ''}" data-service="${f.service}">${tuile(icone(f.icone))}
        <strong>${f.nom}</strong><small>${coupe ? 'coupé' : arrete ? 'arrêté' : f.service}</small>
        ${f.liaison ? `<button type="button" data-cle="l-${f.service}" data-liaison="${f.service}" aria-pressed="${coupe}">${coupe ? 'Renouer le fil' : 'Couper le fil'}</button>` : ''}
        ${o ? (fermee ? `<em>${e(o.nom)} est fermé</em>` : `<button type="button" class="offre-casse" data-cle="o-${f.type}" data-fermer="${f.type}">${RETIRER[f.type]} ${e(o.nom)}</button>`) : ''}</li>`;
    }).join('');
    if ($('.tetes').innerHTML !== html) $('.tetes').innerHTML = html;
    if (actif) $(`[data-cle="${actif}"]`)?.focus();
    main.querySelectorAll('.chaine').forEach((c) => {
      const coupe = coupees.has(c.dataset.service);
      if (c.classList.contains('coupee') && !coupe) c.classList.add('renouee');
      if (coupe) c.classList.remove('renouee');
      c.classList.toggle('coupee', coupe);
    });
  };

  // ---------- Le tissage ----------

  const raconter = () => {
    if (preparation) {
      dire(`Prochain voyage : <strong>${e(preparation.ville)}</strong>, pour ${dt(preparation.total)}. Cassez avant ou après l'avoir lancé.`);
      return;
    }
    if (!voyage) { dire('Aucun voyage pour le moment. Lancez-en un, ou réservez depuis le site : il apparaîtra ici.'); return; }
    const suite = voyage.statut === 'A_TRAITER' ? ' <a href="#/agence">Ouvrir l\'espace agence</a>'
      : ` <a href="#/voyages/${voyage.id}" target="_blank" rel="noopener">Voir la page du client</a>`;
    dire(`<strong>${e(voyage.destination)}</strong>, ${e(voyage.reference)}, ${e(voyage.clientNom)} : ${STATUTS[voyage.statut]}.${suite}`);
  };

  const poser = (x, anime) => {
    etoffe.insertAdjacentHTML('afterbegin', rang(x, anime));
    if (!anime) return;
    const tete = $(`.tetes [data-service="${x.service}"]`);
    tete?.querySelector('.tuile').animate([{ transform: 'scale(1)' }, { transform: 'scale(1.22)' }, { transform: 'scale(1)' }], { duration: 480, delay: 330, easing: 'ease-out' });
  };

  const tisser = async () => {
    if (tissage) return;
    tissage = true;
    while (file.length && vivant) {
      const x = file.shift();
      const anime = !calme();
      poser(x, anime);
      if (anime) await attendre(x.resultat === 'ECHEC' || x.resultat === 'REMPLACEMENT' ? 1350 : 820);
    }
    tissage = false;
    if (vivant) { raconter(); dessinerTetes(); if (voyage && !preparation) annoncer(suivi.textContent); }
  };

  const courrielsDe = (v, liste) => liste.filter((m) => m.sujet.includes(v.reference) && !courriels.has(m.id)).reverse().map((m) => {
    courriels.add(m.id);
    return { service: 'notification-service', resultat: 'OK', message: `E-mail envoyé : « ${m.sujet.replace(/ \(RH-.*\)$/, '')} »`, moment: m.envoyeeLe };
  });

  const vider = () => { file = []; tisses = 0; courriels = new Set(); etoffe.replaceChildren(); };

  /** Suit un voyage. `direct` : ses rangs sont tissés un par un ; sinon l'étoffe apparaît déjà finie. */
  const suivre = (v, liste, direct) => {
    if (voyage?.id !== v.id || preparation) { vider(); preparation = null; }
    voyage = v;
    const rangs = [...v.etapes.slice(tisses), ...courrielsDe(v, liste)].sort((a, b) => (a.moment < b.moment ? -1 : a.moment > b.moment ? 1 : 0));
    tisses = v.etapes.length;
    if (!rangs.length) return;
    if (direct) { dire(`<strong>${e(v.destination)}</strong>, ${e(v.reference)}, ${e(v.clientNom)} : le voyage se tisse.`); file.push(...rangs); tisser(); return; }
    rangs.forEach((x) => poser(x, false));
    raconter();
  };

  const relever = async (premier = false) => {
    if (lecture || !vivant) return;
    lecture = true;
    try {
      const [voyages, courrier, etat, coupures] = await Promise.all([api.tousLesVoyages(true), api.notifications().catch(() => []), api.services().catch(() => ({})), api.coupures()]);
      if (!vivant) return;
      sante = etat; coupees = new Set(coupures);
      if (enPanne) { enPanne = false; raconter(); }
      const recent = voyages[0];
      if (recent && (premier || recent.id > dernierId)) { dernierId = recent.id; suivre(recent, courrier, !premier); }
      else if (voyage && !preparation) { const v = voyages.find((x) => x.id === voyage.id); if (v) suivre(v, courrier, true); }
      else if (!voyage && !preparation) raconter();
      if (!tissage) dessinerTetes();
    } catch (refus) {
      if (!sessionFinie(refus) && vivant) { enPanne = true; dire('voyage-service ne répond pas. La régie réessaie toute seule.', true); }
    } finally { lecture = false; }
  };

  // ---------- Les gestes ----------

  const preparer = async () => {
    const ville = $('#ville').value; const dates = { debut: dansJours(30), fin: dansJours(34), voyageurs: 2 };
    const listes = await Promise.all(TYPES.map((t) => api.offres(t, { ville, ...dates })));
    const vide = TYPES.findIndex((t, i) => !listes[i].length);
    if (vide >= 0) throw new Error(`Plus rien de libre à ${ville} chez ${SERVICES[TYPES[vide]].service}. Choisissez une autre destination ou remettez tout en état.`);
    const offres = {}; let total = 0;
    TYPES.forEach((t, i) => {
      // L'offre au prix du milieu : elle a presque toujours des équivalents
      const o = [...listes[i]].sort((a, b) => a.montant - b.montant)[Math.floor((listes[i].length - 1) / 2)];
      offres[t] = { id: o.id, nom: nomOffre(t, o) }; total += o.montant;
    });
    vider(); voyage = null; connues = new Map();
    preparation = { ville, total, offres, ...dates };
    raconter(); dessinerTetes();
  };

  const lancer = async () => {
    if (!preparation || preparation.ville !== $('#ville').value) await preparer();
    if (!clientId) { const tous = await api.clients(); clientId = (tous.find((c) => c.email === 'amira@exemple.tn') || tous.find((c) => c.role === 'CLIENT') || tous[0]).id; }
    const { offres, debut, fin, voyageurs } = preparation;
    dire('La demande part vers voyage-service.');
    try {
      await api.reserverPour({ clientId, debut, fin, voyageurs, volId: offres.VOL.id, hotelId: offres.HOTEL.id, voitureId: offres.VOITURE.id, supplementMax: 400, numeroCarte: '4000000000000001' });
    } catch (refus) {
      if (refus.statut === 401 || refus.statut === 0) throw refus;
      if (!refus.ressource) { // Refusé avant même de créer le voyage : il n'y a pas de journal à tisser
        const service = FILS.find((f) => refus.message.includes(f.service))?.service || 'voyage-service';
        vider(); file.push({ service, resultat: 'ECHEC', message: refus.message, moment: new Date().toISOString() }); await tisser();
        return;
      }
    }
    await relever();
  };

  const agir = async (bouton, action) => {
    if (occupe) return;
    occupe = true; main.setAttribute('aria-busy', 'true'); if (bouton) bouton.disabled = true;
    try { await action(); } catch (refus) { if (!sessionFinie(refus) && vivant) dire(e(refus.message), true); } finally {
      occupe = false; main.removeAttribute('aria-busy'); if (bouton?.isConnected) bouton.disabled = false;
      if (vivant) dessinerTetes();
    }
  };

  $('#preparer').addEventListener('click', (ev) => agir(ev.currentTarget, preparer));
  $('#lancer').addEventListener('click', (ev) => agir(ev.currentTarget, lancer));
  $('#remettre').addEventListener('click', (ev) => agir(ev.currentTarget, async () => {
    await Promise.all([...coupees].map((s) => api.renouer(s)));
    await rouvrirTout();
    coupees = new Set(); connues = new Map();
    dire('Tous les fils sont renoués et toutes les offres sont ouvertes.');
  }));
  $('.tetes').addEventListener('click', (ev) => {
    const b = ev.target.closest('button');
    if (!b) return;
    if (b.dataset.liaison) {
      const s = b.dataset.liaison;
      agir(b, async () => { 
        if (coupees.has(s)) { await api.renouer(s); coupees.delete(s); dire(`<strong>${s}</strong> répond de nouveau.`); }
        else { await api.couper(s); coupees.add(s); dire(`<strong>${s}</strong> ne répond plus. Lancez un voyage pour voir la réaction de voyage-service.`); }
      });
    } else if (b.dataset.fermer) {
      const type = b.dataset.fermer; const o = offresVisibles()[type];
      agir(b, async () => { await api.modifierOffre(type, { ...(await api.offre(type, o.id)), ouvert: false }); connues.set(`${type}${o.id}`, false); });
    }
  });

  dessinerTetes();
  await relever(true);
  const minuterie = setInterval(relever, 1200);
  function arreter() { vivant = false; clearInterval(minuterie); sortir(); }
  return arreter;
}
