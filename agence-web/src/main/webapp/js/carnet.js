// Le carnet de voyage : cartes d'embarquement, bons d'hôtel et de voiture, agenda et valise.

import { api, sessions } from './api.js';
import { demanderCompte, LIVREES, resume } from './ecrans.js';
import { definirContexte } from './coulisses.js';
import { VILLES, avion, facade, voiture, vue, code39 } from './dessins.js';
import { e, aVille, nuits, pluriel, dansJours, annoncer } from './outils.js';

const AEROPORTS = { Tunis: 'TUN', Istanbul: 'IST', Rome: 'FCO', Paris: 'ORY', Marrakech: 'RAK', Barcelone: 'BCN', 'Le Caire': 'CAI' };
const VALISE = ['Passeport valide', 'Permis de conduire pour la voiture', 'Carte bancaire', 'Chargeur de téléphone', 'Médicaments habituels', 'Ce carnet, imprimé ou sur le téléphone'];

const jour = (iso, o = { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' }) => new Date(`${iso}T00:00:00`).toLocaleDateString('fr-FR', o);

// ---------- L'agenda (.ics) ----------

const net = (t) => String(t).replace(/[\\;,]/g, '\\$&').replace(/\n/g, '\\n');
const moment = (date, h) => `${date.replace(/-/g, '')}T${h.replace(':', '')}00`;

function agenda(v, vol, hotel) {
  const evenement = (cle, titre, lignes, detail) => ['BEGIN:VEVENT', `UID:${v.reference}-${cle}@rihla`, `DTSTAMP:${new Date().toISOString().replace(/[-:]|\.\d+/g, '')}`, `SUMMARY:${net(titre)}`, ...lignes, `DESCRIPTION:${net(detail)}`, 'END:VEVENT'];
  const ref = `Référence ${v.reference}`;
  return ['BEGIN:VCALENDAR', 'VERSION:2.0', 'PRODID:-//Rihla//Carnet de voyage//FR', 'CALSCALE:GREGORIAN',
    ...(vol ? [
      ...evenement('aller', `Vol ${vol.numero} Tunis, ${v.destination}`, [`DTSTART:${moment(v.debut, vol.heureDepart)}`, `DTEND:${moment(v.debut, vol.heureArrivee)}`], `${vol.compagnie}. ${ref}`),
      ...evenement('retour', `Vol de retour ${v.destination}, Tunis`, [`DTSTART:${moment(v.fin, vol.heureRetour)}`, 'DURATION:PT3H'], `${vol.compagnie}. ${ref}`)] : []),
    ...evenement('hotel', `${hotel?.nom || 'Hôtel'}, ${v.destination}`, [`DTSTART;VALUE=DATE:${v.debut.replace(/-/g, '')}`, `DTEND;VALUE=DATE:${v.fin.replace(/-/g, '')}`], ref),
    'END:VCALENDAR', ''].join('\r\n');
}

function telecharger(nom, texte, type) {
  const lien = document.createElement('a');
  lien.href = URL.createObjectURL(new Blob([texte], { type }));
  lien.download = nom; lien.click();
  setTimeout(() => URL.revokeObjectURL(lien.href), 1000);
}
export { telecharger };

// ---------- Les billets ----------

const donnees = (liste) => `<dl>${liste.filter(([, x]) => x).map(([t, x]) => `<div><dt>${t}</dt><dd>${e(x)}</dd></div>`).join('')}</dl>`;

function embarquement(v, vol, retour) {
  const [de, vers] = retour ? [v.destination, 'Tunis'] : ['Tunis', v.destination];
  return `<article class="passe" style="--livree:${LIVREES[vol.compagnie] || 'var(--porte)'}" aria-label="Vol ${retour ? 'retour' : 'aller'}">
    <header><strong>${e(vol.compagnie)}</strong><span>${retour ? 'Retour' : 'Aller'}</span></header>
    <div class="passe-corps"><div class="route"><div><b>${AEROPORTS[de] || e(de)}</b><span>${e(de)}</span></div><i>${avion()}</i><div><b>${AEROPORTS[vers] || e(vers)}</b><span>${e(vers)}</span></div></div>
      ${donnees([['Passager', v.clientNom], ['Voyageurs', v.voyageurs], ['Date', jour(retour ? v.fin : v.debut)], ['Départ', retour ? vol.heureRetour : vol.heureDepart], ['Arrivée', retour ? '' : vol.heureArrivee], ['Trajet', vol.escales ? pluriel(vol.escales, 'escale') : 'direct']])}</div>
    <div class="souche"><dl><div><dt>${retour ? 'Compagnie' : 'Vol'}</dt><dd>${e(retour ? vol.compagnie : vol.numero)}</dd></div><div><dt>Référence</dt><dd>${e(v.reference)}</dd></div></dl>${code39(v.reference)}</div></article>`;
}

function bon(v, classe, titre, image, nom, infos) {
  return `<article class="passe ${classe}" aria-label="${titre}"><header><strong>${titre}</strong><span>${jour(v.debut, { day: 'numeric', month: 'short' })} au ${jour(v.fin, { day: 'numeric', month: 'short' })}</span></header>
    <div class="passe-corps avec-image">${image}<div><h3>${e(nom)}</h3>${donnees(infos)}</div></div>
    <div class="souche"><dl><div><dt>Au nom de</dt><dd>${e(v.clientNom)}</dd></div><div><dt>Référence</dt><dd>${e(v.reference)}</dd></div></dl>${code39(v.reference)}</div></article>`;
}

export async function carnet(main, id) {
  definirContexte(null);
  if (!sessions.CLIENT) { demanderCompte(main, 'Connectez-vous pour ouvrir ce carnet', 'Chaque carnet n\'est visible que par son voyageur.', () => carnet(main, id)); return; }
  main.innerHTML = '<div class="page"><p class="attente">Préparation du carnet.</p></div>';
  let v;
  try { v = await api.voyage(id); } catch (refus) {
    main.innerHTML = `<div class="page"><h1>Carnet indisponible</h1><p>${e(refus.message)}</p><p><a class="secondaire" href="#/mes-voyages">Voir mes voyages</a></p></div>`; return;
  }
  if (v.statut !== 'CONFIRMEE') {
    main.innerHTML = `<div class="page"><h1>Ce carnet n'est pas encore prêt</h1><p>Il s'ouvre quand le vol, l'hôtel et la voiture sont confirmés.</p><p><a class="secondaire" href="#/voyages/${id}">Revenir au voyage</a></p></div>`; return;
  }
  const de = (type) => v.prestations.find((p) => p.active && p.type === type);
  // Les horaires et les adresses restent chez les partenaires : on les relit, et on se contente de la copie si l'un d'eux est absent
  const [vol, hotel, auto] = await Promise.all(['VOL', 'HOTEL', 'VOITURE'].map((t) => api.offre(t, de(t).offreId).catch(() => null)));
  if (!main.querySelector('.attente')) return;
  const reste = Math.round((new Date(`${v.debut}T00:00:00`) - new Date(`${dansJours(0)}T00:00:00`)) / 86400000);
  const cle = `rihla-valise-${v.reference}`; const pris = new Set(JSON.parse(localStorage.getItem(cle) || '[]'));

  main.innerHTML = `<div class="page carnet"><header class="carnet-tete">${vue(v.destination)}<div><h1>Votre carnet pour ${e(v.destination)}</h1><p class="chapeau">${resume(v)}</p>
      <p class="rebours">${reste > 1 ? `Départ dans <strong>${reste}</strong> jours` : reste === 1 ? 'Départ <strong>demain</strong>' : reste === 0 ? 'Départ <strong>aujourd\'hui</strong>' : 'Voyage commencé'}</p>
      <p class="gestes"><button type="button" class="principal" id="agenda">Ajouter à mon agenda</button> <button type="button" class="secondaire" id="imprimer">Imprimer</button> <a href="#/voyages/${id}">Revenir au voyage</a></p></div></header>
    <div class="billets">${vol ? embarquement(v, vol, false) + embarquement(v, vol, true) : bon(v, '', 'Vol', '', de('VOL').nom, [['Détail', de('VOL').detail]])}
      ${bon(v, 'sejour', 'Bon d\'hôtel', hotel ? facade(hotel) : '', de('HOTEL').nom, [['Quartier', hotel?.quartier], ['Catégorie', hotel && pluriel(hotel.etoiles, 'étoile')], ['Séjour', `${pluriel(nuits(v.debut, v.fin), 'nuit')}, ${pluriel(Math.ceil(v.voyageurs / 2), 'chambre')}`], ['Compris', hotel?.atouts]])}
      ${bon(v, 'route-libre', 'Bon de voiture', auto ? voiture(auto) : '', de('VOITURE').nom, [['Loueur', auto?.loueur], ['Boîte', auto?.boite], ['Places', auto?.sieges]])}</div>
    <section class="valise"><h2>Votre valise</h2><p id="compte-valise"></p><ul>${VALISE.map((x, i) => `<li><label><input type="checkbox" value="${i}" ${pris.has(i) ? 'checked' : ''}><span>${x}</span></label></li>`).join('')}</ul></section></div>`;
  main.querySelectorAll('.billets .passe').forEach((p, n) => p.style.setProperty('--n', n));
  document.title = `Carnet ${v.reference} | Rihla`;
  const compter = () => { main.querySelector('#compte-valise').textContent = pris.size === VALISE.length ? `Tout est prêt. Bon voyage ${aVille(v.destination)} !` : `${pris.size} sur ${VALISE.length} dans la valise.`; };
  compter();
  main.querySelector('.valise').addEventListener('change', (ev) => {
    const n = Number(ev.target.value); if (ev.target.checked) pris.add(n); else pris.delete(n);
    localStorage.setItem(cle, JSON.stringify([...pris])); compter();
  });
  main.querySelector('#agenda').addEventListener('click', () => { telecharger(`rihla-${v.reference}.ics`, agenda(v, vol, hotel), 'text/calendar;charset=utf-8'); annoncer('Fichier d\'agenda téléchargé.'); });
  main.querySelector('#imprimer').addEventListener('click', () => print());
  return () => { document.title = 'Rihla, agence de voyages'; }; // eslint-disable-line consistent-return
}
