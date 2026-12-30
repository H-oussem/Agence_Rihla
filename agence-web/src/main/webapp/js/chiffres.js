// Les chiffres de l'agence, calculés à partir des voyages de voyage-service.

import { api, sessions } from './api.js';
import { definirContexte } from './coulisses.js';
import { entreeAgence, ongletsAgence } from './agence.js';
import { telecharger } from './carnet.js';
import { e, dt, pluriel, compter } from './outils.js';

const NOMS = { CONFIRMEE: 'Prêts', A_TRAITER: 'À traiter', ANNULEE: 'Annulés', EN_ATTENTE: 'En préparation' };

/** Un classement en barres : une seule mesure, une seule couleur, la valeur écrite au bout. */
function barres(lignes, ecrire, vide) {
  if (!lignes.length) return `<p class="vide">${vide}</p>`;
  const max = Math.max(...lignes.map((l) => l.valeur));
  return `<ul class="barres">${lignes.map((l) => `<li title="${e(l.nom)} : ${e(ecrire(l.valeur))}${l.plus ? `, ${e(l.plus)}` : ''}"><span>${e(l.nom)}</span><i><b style="width:${(l.valeur / max) * 100}%"></b></i><strong>${ecrire(l.valeur)}</strong></li>`).join('')}</ul>`;
}

function grouper(liste, cle, valeur) {
  const m = new Map();
  liste.forEach((x) => m.set(cle(x), (m.get(cle(x)) || 0) + valeur(x)));
  return [...m].map(([nom, v]) => ({ nom, valeur: v })).sort((a, b) => b.valeur - a.valeur);
}

const csv = (x) => `"${String(x ?? '').replace(/^([=+\-@])/, "'$1").replace(/"/g, '""')}"`;

export async function chiffres(main) {
  definirContexte(null);
  if (!sessions.AGENT) { entreeAgence(main, 'Les chiffres', () => chiffres(main)); return; }
  main.innerHTML = `<div class="page">${ongletsAgence('chiffres')}<h1>Les chiffres de l'agence</h1><div id="bilan"><p class="attente">Calcul en cours.</p></div></div>`;
  const zone = main.querySelector('#bilan');
  let voyages;
  try { voyages = await api.tousLesVoyages(); } catch (refus) {
    if (refus.statut === 401) { chiffres(main); return; }
    zone.innerHTML = `<p class="erreur">${e(refus.message)}</p>`; return;
  }
  if (!voyages.length) { zone.innerHTML = '<p class="vide">Aucun voyage pour le moment. <a href="#/regie">Lancez-en un depuis la régie</a>.</p>'; return; }
  const prets = voyages.filter((v) => v.statut === 'CONFIRMEE');
  const sauves = prets.filter((v) => v.prestations.some((p) => p.statut === 'REMPLACEE'));
  const ventes = prets.reduce((s, v) => s + v.montantPaye, 0); const garde = sauves.reduce((s, v) => s + v.montantPaye, 0);
  const cout = prets.reduce((s, v) => s + v.priseEnCharge, 0);
  // Un voyage annulé garde dans son journal le montant débité, puis la ligne du remboursement
  const rembourses = voyages.filter((v) => v.etapes.some((x) => x.service === 'paiement-soap' && /^Paiement remboursé/.test(x.message)));
  const debite = (v) => Number(v.etapes.map((x) => x.message.match(/^Paiement de ([\d.,]+) DT/)?.[1]).find(Boolean)?.replace(',', '.') || 0);
  const rendu = rembourses.reduce((s, v) => s + (debite(v) || v.montantPaye), 0);
  const perdues = voyages.flatMap((v) => v.prestations.filter((p) => p.statut === 'REMPLACEE'));
  const pannes = voyages.flatMap((v) => v.etapes.filter((x) => x.resultat === 'ECHEC'));
  zone.innerHTML = `<p class="phare"><strong>${dt(garde)}</strong><span>de ventes gardées grâce aux remplacements, sur ${dt(ventes)} vendus. Les réparations ont coûté ${dt(cout)} à l'agence.</span></p>
    <dl class="etats">${Object.entries(NOMS).map(([s, nom]) => `<div><dt>${nom}</dt><dd>${voyages.filter((v) => v.statut === s).length}</dd></div>`).join('')}<div><dt>Sauvés par un remplacement</dt><dd>${sauves.length}</dd></div><div><dt>Remboursé aux clients</dt><dd>${dt(rendu)}</dd></div></dl>
    <div class="tableaux"><section><h2>Ventes par destination</h2>${barres(grouper(prets, (v) => v.destination, (v) => v.montantPaye), dt, 'Aucune vente pour le moment.')}</section>
      <section><h2>Offres les plus remplacées</h2>${barres(grouper(perdues, (p) => p.nom, () => 1).slice(0, 6), (n) => `${n} fois`, 'Aucune offre n\'a dû être remplacée.')}</section>
      <section><h2>Échecs rencontrés par service</h2>${barres(grouper(pannes, (x) => x.service, () => 1), (n) => pluriel(n, 'échec'), 'Aucun échec.')}</section></div>
    <p class="gestes"><button type="button" class="secondaire" id="exporter">Exporter les voyages (CSV)</button></p>`;
  compter(zone.querySelector('.phare strong'), garde, dt);
  zone.querySelector('#exporter').addEventListener('click', () => {
    const lignes = [['Référence', 'Client', 'Destination', 'Départ', 'Retour', 'Voyageurs', 'Statut', 'Prix annoncé', 'Payé', 'Pris en charge', 'Facture'],
      ...voyages.map((v) => [v.reference, v.clientNom, v.destination, v.debut, v.fin, v.voyageurs, v.statut, v.montantPrevu, v.montantPaye, v.priseEnCharge, v.numeroFacture])];
    telecharger('rihla-voyages.csv', `\ufeff${lignes.map((l) => l.map(csv).join(';')).join('\r\n')}`, 'text/csv;charset=utf-8');
  });
}
