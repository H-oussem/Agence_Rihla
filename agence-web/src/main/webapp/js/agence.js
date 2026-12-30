// L'espace de l'agence : ce que l'automatisme n'a pas pu régler seul.

import { api, sessions, fermerSession } from './api.js';
import { formulaireCompte } from './compte.js';
import { definirContexte } from './coulisses.js';
import { vue } from './dessins.js';
import { e, dt, periode, pluriel, annoncer } from './outils.js';

const NOMS = { VOL: 'le vol', HOTEL: "l'hôtel", VOITURE: 'la voiture' };

/** L'élément perdu et jamais remplacé, s'il y en a un. */
function manquant(v) {
  const derniers = Object.keys(NOMS).map((type) => v.prestations.filter((p) => p.type === type).pop());
  if (derniers.some((p) => p?.statut === 'LIBEREE')) return null;
  return derniers.find((p) => p?.statut === 'REMPLACEE') || null;
}

function dossier(v) {
  const perdu = manquant(v);
  const dernier = [...v.etapes].reverse().find((x) => x.resultat === 'ECHEC');
  const plafond = perdu ? Math.ceil((perdu.montant * 0.5) / 50) * 50 : 0;
  return `<li class="dossier" data-id="${v.id}">${vue(v.destination)}<div>
    <h3>${e(v.clientNom)}, ${e(v.destination)}</h3>
    <p>${v.reference}, ${periode(v.debut, v.fin)}, ${pluriel(v.voyageurs, 'voyageur')}. Payé : ${v.montantPaye == null ? 'à vérifier' : dt(v.montantPaye)}.</p>
    <p class="cause">${perdu ? `Il manque ${NOMS[perdu.type]} : ${e(perdu.nom)} (${dt(perdu.montant)}) n'est plus disponible.` : e(dernier?.message || '')}</p>
    ${perdu ? `<form class="reparer"><label>L'agence peut payer jusqu'à<span class="avec-unite"><input name="plafond" type="number" min="0" step="50" value="${plafond}" required> DT de plus</span></label><button class="principal">Chercher un équivalent</button></form>` : ''}
    <button type="button" class="${perdu ? 'lien' : 'principal'}" data-annuler>${perdu ? 'Annuler et rembourser le client' : 'Terminer l\'annulation et le remboursement'}</button>
    <p class="erreur" role="alert"></p></div></li>`;
}

export const ongletsAgence = (ici) => `<nav class="onglets" aria-label="Espace agence">${[['dossiers', '#/agence', 'À traiter'], ['chiffres', '#/agence/chiffres', 'Chiffres'], ['catalogue', '#/agence/catalogue', 'Catalogue'], ['regie', '#/regie', 'Régie']].map(([cle, adresse, nom]) => `<a href="${adresse}" ${ici === cle ? 'aria-current="page"' : ''}>${nom}</a>`).join('')}</nav>`;

/** Les pages de l'agence demandent toutes le compte d'un agent. */
export function entreeAgence(main, titre, apres) {
  main.innerHTML = `<div class="page etroite"><h1>${titre}</h1><p class="chapeau">Cette page est réservée au personnel de l'agence.</p><div id="formulaire"></div></div>`;
  formulaireCompte(main.querySelector('#formulaire'), 'AGENT', apres);
}

export async function agence(main) {
  definirContexte(null);
  if (!sessions.AGENT) {
    main.innerHTML = '<div class="page etroite"><h1>Espace agence</h1><p class="chapeau">Réservé au personnel. Ici se règlent les voyages que le système n\'a pas pu réparer seul.</p><div id="formulaire"></div></div>';
    formulaireCompte(main.querySelector('#formulaire'), 'AGENT', () => agence(main));
    return;
  }
  main.innerHTML = `<div class="page">${ongletsAgence('dossiers')}<div class="titre-ligne"><h1>Espace agence</h1><button type="button" class="lien" id="sortir">Quitter</button></div><div id="tableau"><p class="attente">Lecture des voyages.</p></div></div>`;
  main.querySelector('#sortir').addEventListener('click', () => { fermerSession('AGENT'); agence(main); });
  const tableau = main.querySelector('#tableau');

  const charger = async (nouvelle = '') => {
    let voyages;
    try { voyages = await api.tousLesVoyages(); } catch (refus) {
      if (refus.statut === 401) { agence(main); return; }
      tableau.innerHTML = `<p class="erreur">${e(refus.message)}</p>`; return;
    }
    const aTraiter = voyages.filter((v) => v.statut === 'A_TRAITER');
    const sansFacture = voyages.filter((v) => v.statut === 'CONFIRMEE' && !v.numeroFacture);
    const prets = voyages.filter((v) => v.statut === 'CONFIRMEE');
    const sauves = prets.filter((v) => v.prestations.some((p) => p.statut === 'REMPLACEE'));
    const cout = prets.reduce((s, v) => s + v.priseEnCharge, 0);
    tableau.innerHTML = `<p class="chapeau">${pluriel(prets.length, 'voyage')} ${prets.length > 1 ? 'prêts' : 'prêt'}, dont ${sauves.length} ${sauves.length > 1 ? 'sauvés' : 'sauvé'} par un remplacement. L'agence a payé ${dt(cout)} pour les réparer.</p>
      <p class="nouvelle" role="status">${e(nouvelle)}</p>
      <section><h2>À traiter</h2>${aTraiter.length ? `<ul class="dossiers">${aTraiter.map(dossier).join('')}</ul>` : '<p class="vide">Aucun voyage en difficulté.</p>'}</section>
      <section><h2>Factures à émettre</h2>${sansFacture.length ? `<ul class="factures">${sansFacture.map((v) => `<li data-id="${v.id}"><span><strong>${e(v.clientNom)}</strong> ${v.reference}, ${dt(v.montantPaye)}</span><button type="button" class="secondaire" data-facturer>Émettre la facture</button></li>`).join('')}</ul>` : '<p class="vide">Toutes les factures sont émises.</p>'}</section>`;
    if (nouvelle) annoncer(nouvelle);
  };

  const agir = async (element, action, succes) => {
    const boutons = element.querySelectorAll('button'); const erreur = element.querySelector('.erreur');
    boutons.forEach((b) => { b.disabled = true; });
    if (erreur) erreur.textContent = '';
    try { await charger(succes(await action())); } catch (refus) {
      if (refus.statut === 401) { agence(main); return; }
      if (erreur) erreur.textContent = refus.message; else await charger(refus.message);
      boutons.forEach((b) => { b.disabled = false; });
    }
  };

  tableau.addEventListener('submit', (ev) => {
    ev.preventDefault();
    const li = ev.target.closest('.dossier');
    const plafond = Number(ev.target.plafond.value);
    agir(li, () => api.reparer(li.dataset.id, plafond), (v) => {
      const p = v.prestations.filter((x) => x.active && x.remplace).pop();
      return `Voyage ${v.reference} réparé : ${p.nom} remplace ${p.remplace}. Le client est prévenu.`;
    });
  });
  tableau.addEventListener('click', (ev) => {
    const li = ev.target.closest('[data-id]');
    if (ev.target.matches('[data-annuler]')) {
      if (ev.target.dataset.annuler !== 'sur') { ev.target.dataset.annuler = 'sur'; ev.target.textContent = 'Confirmer : tout annuler et rembourser'; return; }
      agir(li, () => api.annulerPourClient(li.dataset.id), () => 'Voyage annulé. Le client est prévenu.');
    }
    if (ev.target.matches('[data-facturer]')) agir(li, () => api.facturer(li.dataset.id), (f) => `Facture ${f.numero} émise.`);
  });
  await charger();
}
