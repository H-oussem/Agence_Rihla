// Le fil du voyage : l'élément central de l'interface.
// Un fil relie le vol, l'hôtel et la voiture. Quand une réservation tombe, le fil casse ;
// quand elle est remplacée, un fil neuf est noué au même endroit.

import { TYPES, SERVICES } from './api.js';
import { icone } from './dessins.js';
import { e, dt, attendre, calme } from './outils.js';

const NOMS = { VOL: 'Vol', HOTEL: 'Hôtel', VOITURE: 'Voiture' };

/** Rejoue les étapes du journal et donne l'état du fil après chacune. */
export function etatDuFil(voyage, nombreEtapes = voyage.etapes.length) {
  const postes = {};
  TYPES.forEach((type) => {
    postes[type] = { etat: 'attente', rang: -1, tombes: [], toutes: voyage.prestations.filter((p) => p.type === type) };
  });
  let change = null;
  voyage.etapes.slice(0, nombreEtapes).forEach((etape) => {
    change = null;
    const p = postes[etape.type];
    if (!p || etape.service !== SERVICES[etape.type].service) return;
    const avant = p.etat;
    if (etape.resultat === 'OK') { p.rang++; p.etat = 'ok'; }
    if (etape.resultat === 'ECHEC' && p.etat !== 'casse' && !etape.message.includes('libéré')) {
      if (p.etat === 'attente') p.rang++;
      if (p.toutes[p.rang]) p.tombes.push(p.toutes[p.rang]);
      p.etat = 'casse';
    }
    if (etape.resultat === 'REMPLACEMENT') { p.rang++; p.etat = 'repare'; }
    if (etape.resultat === 'COMPENSATION') p.etat = 'libere';
    if (p.etat !== avant || etape.resultat === 'REMPLACEMENT') change = etape.type;
  });
  TYPES.forEach((type) => { const p = postes[type]; p.courant = p.etat === 'casse' ? null : p.toutes[p.rang]; });
  return { ville: voyage.destination, postes, change };
}

export const tuile = (contenu, classe = '') => `<span class="tuile ${classe}"><svg viewBox="-50 -50 100 100" aria-hidden="true"><path d="M-34 -34H34V34H-34ZM0 -48L48 0 0 48 -48 0Z"/></svg>${contenu}</span>`;

function etiquette(type, p) {
  if (p.etat === 'casse') return `<strong>${NOMS[type]} à remplacer</strong><span>Recherche d'un équivalent</span>`;
  if (!p.courant) return `<strong>${NOMS[type]}</strong><span>En attente</span>`;
  const c = p.courant;
  return `<strong>${e(c.nom)}</strong><span>${e(c.detail)}</span><b>${dt(c.montant)}</b>`;
}

function dessiner(conteneur, etat, change) {
  const large = conteneur.clientWidth;
  const vertical = large < 680;
  const casse = TYPES.some((t) => etat.postes[t].tombes.length);
  const noeuds = [
    { type: 'DEPART', x: 0, texte: '<strong>Tunis</strong><span>Départ</span>' },
    ...TYPES.map((type) => ({ type, poste: etat.postes[type], texte: etiquette(type, etat.postes[type]) })),
    { type: 'ARRIVEE', texte: `<strong>${e(etat.ville)}</strong><span>${TYPES.some((t) => etat.postes[t].etat === 'libere') ? 'Annulé' : 'Bon voyage'}</span>` },
  ];
  let y0 = 34;
  noeuds.forEach((n, i) => {
    if (vertical) {
      n.x = 36; n.y = y0;
      y0 += n.poste ? (n.poste.tombes.length ? 158 : 116) : 92;
    } else {
      n.x = 62 + (i * (large - 124)) / 4; n.y = 142;
    }
  });
  const haut = vertical ? y0 - 40 : (casse ? 338 : 192);

  const lien = (a, b) => (vertical
    ? `M${a.x} ${a.y}C${a.x - 13} ${a.y + (b.y - a.y) * 0.35} ${a.x + 13} ${a.y + (b.y - a.y) * 0.65} ${b.x} ${b.y}`
    : `M${a.x} ${a.y}Q${(a.x + b.x) / 2} ${a.y + 30} ${b.x} ${b.y}`);
  let fils = ''; let bouts = '';
  for (let i = 0; i < noeuds.length - 1; i++) {
    const a = noeuds[i]; const b = noeuds[i + 1];
    const etats = [a.poste?.etat, b.poste?.etat];
    const neuf = etats.includes('repare'); const absent = etats.includes('casse');
    const classe = absent ? 'absent' : etats.includes('libere') ? 'libere' : etats.includes('attente') ? 'attente' : neuf ? 'neuf' : 'tendu';
    const anime = change && (a.type === change || b.type === change) ? 'anime' : '';
    if (!absent) fils += `<path class="${classe} ${anime}" pathLength="1" d="${lien(a, b)}"/>`;
    if (classe === 'neuf') {
      const s = a.poste?.etat === 'repare' ? 1 : -1; const n = s === 1 ? b : a;
      const [kx, ky] = vertical ? [n.x, n.y - s * 34] : [n.x - s * 42, n.y + 11];
      bouts += `<path class="noeud ${anime}" transform="translate(${kx} ${ky})${vertical ? ' rotate(90)' : ''}" d="M-12 1C-6 -11 9 -11 8 -1S-6 9 -6 0S6 -7 13 2"/>`;
    }
  }
  let html = '';
  noeuds.forEach((n, i) => {
    const p = n.poste; const anime = n.type === change ? 'anime' : '';
    const classe = p ? p.etat : 'borne';
    const place = vertical ? `left:${n.x + 46}px;top:${n.y - 30}px;width:${large - n.x - 52}px` : `left:${n.x}px;bottom:${haut - n.y + 46}px;width:${p ? (large - 124) / 4 - 12 : 120}px`;
    html += `<div class="poste ${classe} ${anime}" style="left:${n.x}px;top:${n.y}px">${tuile(p?.etat === 'casse' ? '<i>?</i>' : icone(n.type))}</div>`;
    let ancien = '';
    if (p?.tombes.length) {
      const noms = p.tombes.map((t) => `<s>${e(t.nom)}</s>`).join(' puis ');
      if (vertical) {
        ancien = `<em class="ancien">${noms}<small>${p.tombes.length > 1 ? 'plus disponibles' : 'plus disponible'}</small></em>`;
        bouts += `<path class="coupe ${anime}" pathLength="1" d="M${n.x + 8} ${n.y + 34}q16 14 8 34q-5 12 6 20"/>`;
      } else {
        const yt = 268; const g = noeuds[i - 1]; const d = noeuds[i + 1]; const pas = (large - 124) / 4;
        bouts += `<g class="coupe ${anime}">
          <path pathLength="1" d="M${g.x + 24} ${n.y + 14}q${pas * 0.2} 14 ${pas * 0.2} 56q0 16 10 24"/><path pathLength="1" d="M${d.x - 24} ${n.y + 14}q${-pas * 0.2} 14 ${-pas * 0.2} 56q0 16 -10 24"/>
          <path pathLength="1" d="M${n.x - 24} ${yt - 4}q${-pas * 0.16} 4 ${-pas * 0.2} -22"/><path pathLength="1" d="M${n.x + 24} ${yt - 4}q${pas * 0.16} 4 ${pas * 0.2} -22"/></g>`;
        html += `<div class="poste tombe ${anime && (p.etat === 'casse') ? 'anime' : ''}" style="left:${n.x}px;top:${yt}px">${tuile(icone(n.type))}</div>
          <p class="etiquette tombee" style="left:${n.x}px;top:${yt + 34}px;width:${pas + 40}px">${noms} ${p.tombes.length > 1 ? 'ne sont plus disponibles' : "n'est plus disponible"}</p>`;
      }
    }
    html += `<div class="etiquette ${classe} ${anime} ${vertical ? 'cote' : ''}" style="${place}">${ancien}${n.texte}</div>`;
  });
  conteneur.style.height = `${haut}px`;
  conteneur.innerHTML = `<svg class="fils" width="${large}" height="${haut}" aria-hidden="true">${fils}${bouts}</svg>${html}`;
}

/** Fabrique un fil dans un conteneur ; il se redessine quand la largeur change. */
export function creerFil(conteneur) {
  conteneur.classList.add('fil');
  let dernier = null; let largeur = 0; let lecture = 0;
  const observateur = new ResizeObserver(() => {
    if (dernier && conteneur.clientWidth !== largeur) { largeur = conteneur.clientWidth; dessiner(conteneur, dernier, null); }
  });
  observateur.observe(conteneur);
  const montrer = (etat, change = null) => { dernier = etat; largeur = conteneur.clientWidth; dessiner(conteneur, etat, change); };
  return {
    montrer,
    /** Joue les étapes de `depuis` jusqu'à la fin. Renvoie false si une autre lecture l'a remplacée. */
    async jouer(voyage, depuis, surEtape = () => {}) {
      const moi = ++lecture;
      const rapide = calme();
      montrer(etatDuFil(voyage, depuis));
      for (let n = depuis + 1; n <= voyage.etapes.length; n++) {
        const etat = etatDuFil(voyage, n);
        if (!rapide) await attendre(etat.change ? 620 : 380);
        if (moi !== lecture || !conteneur.isConnected) return false;
        montrer(etat, rapide ? null : etat.change);
        surEtape(n);
        const r = voyage.etapes[n - 1].resultat;
        if (!rapide && (r === 'ECHEC' || r === 'REMPLACEMENT')) await attendre(950);
      }
      return moi === lecture;
    },
    arreter() { lecture++; },
    detruire() { lecture++; observateur.disconnect(); },
  };
}
