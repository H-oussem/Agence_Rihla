// Après une réparation : trois brins partent du fil, et le client noue celui qu'il préfère.

import { api, TYPES } from './api.js';
import { e, dt, attendre, calme } from './outils.js';

const TEXTES = {
  VOL: ['Vous préférez un autre vol ?', 'ce vol'],
  HOTEL: ['Vous préférez un autre hôtel ?', 'cet hôtel'],
  VOITURE: ['Vous préférez une autre voiture ?', 'cette voiture'],
};
const HAUT = 96;

/** Un brin descend du poste réparé (depart) jusqu'au milieu d'une carte (arrivee). */
const brin = (depart, arrivee) => `M${depart} 0C${depart} ${HAUT * 0.62} ${arrivee} ${HAUT * 0.3} ${arrivee} ${HAUT}`;

/**
 * Affiche les équivalents dans `zone`. `ligne` dessine une offre comme sur la page de composition,
 * `apres` est appelée quand le voyage a changé. Renvoie une fonction de nettoyage.
 */
export function proposerChoix(zone, v, prestation, ligne, apres) {
  let vivant = true; let offres = []; let observateur = null;
  const [question, objet] = TEXTES[prestation.type];

  const tracer = () => {
    const svg = zone.querySelector('.brins');
    if (!svg) return;
    const large = zone.clientWidth;
    const depart = 62 + ((TYPES.indexOf(prestation.type) + 1) * (large - 124)) / 4; // La même place que sur le fil
    svg.setAttribute('viewBox', `0 0 ${large} ${HAUT}`);
    const gauche = zone.getBoundingClientRect().left;
    zone.querySelectorAll('.option').forEach((carte, i) => {
      const r = carte.getBoundingClientRect();
      svg.children[i].setAttribute('d', brin(depart, r.left - gauche + r.width / 2));
    });
  };

  const choisir = async (i) => {
    const boutons = zone.querySelectorAll('button'); const erreur = zone.querySelector('.erreur');
    boutons.forEach((b) => { b.disabled = true; });
    erreur.textContent = '';
    try {
      await api.choisir(v.id, prestation.id, offres[i].id);
      if (!vivant) return;
      zone.classList.add('noue');
      zone.querySelectorAll('.option, .brins path').forEach((x) => x.classList.toggle('retenu', Number(x.dataset.i) === i));
      if (!calme()) await attendre(850);
      if (vivant) apres();
    } catch (refus) {
      if (!vivant) return;
      await charger();
      const texte = zone.querySelector('.erreur');
      if (texte) texte.textContent = refus.message;
    }
  };

  const charger = async () => {
    let fiches;
    try {
      offres = await api.equivalents(v.id, prestation.id);
      if (offres.length < 2) { zone.replaceChildren(); return; }
      fiches = await Promise.all(offres.map((o) => api.estimation(prestation.type, o.id, v)));
    } catch { zone.replaceChildren(); return; } // Le voyage est déjà complet : ce choix est un plus, pas une étape
    if (!vivant) return;
    zone.classList.remove('noue');
    zone.innerHTML = `<div class="choix-texte"><h2>${question}</h2><p>${e(prestation.nom)} est réservé, votre voyage est complet. Vous pouvez changer sans rien payer : l'agence règle la différence.</p>
      <p class="erreur" role="alert"></p></div>
      <svg class="brins" preserveAspectRatio="none" aria-hidden="true">${offres.map((o, i) => `<path data-i="${i}" class="${i ? '' : 'garde'}" pathLength="1"/>`).join('')}</svg>
      <ul class="options">${fiches.map((f, i) => {
        const l = ligne(f);
        return `<li class="option ${i ? '' : 'garde'}" data-i="${i}">${l.image}<span class="description">${l.texte}</span>
          <p class="valeur">${i ? `Valeur ${dt(offres[i].montant)}, déjà réglée` : 'Gardé pour vous'}</p>
          <button type="button" class="${i ? 'secondaire' : 'principal'}" data-i="${i}">${i ? 'Choisir' : 'Garder'} ${objet}<span class="invisible"> : ${e(offres[i].nom)}</span></button></li>`;
      }).join('')}</ul>`;
    tracer();
  };

  const viser = (ev) => {
    const i = ev.target.closest?.('.option')?.dataset.i;
    zone.querySelectorAll('.brins path').forEach((p) => p.classList.toggle('vise', p.dataset.i === i));
  };
  const clic = (ev) => { const b = ev.target.closest('button[data-i]'); if (b) choisir(Number(b.dataset.i)); };
  zone.addEventListener('pointerover', viser);
  zone.addEventListener('focusin', viser);
  zone.addEventListener('click', clic);
  observateur = new ResizeObserver(tracer);
  observateur.observe(zone);
  charger();
  return () => {
    vivant = false; observateur.disconnect();
    zone.removeEventListener('pointerover', viser); zone.removeEventListener('focusin', viser); zone.removeEventListener('click', clic);
    zone.classList.remove('noue'); zone.replaceChildren();
  };
}
