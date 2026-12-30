// Le tableau des départs : les vrais vols de vol-service, sur des clapets qui tournent comme dans une aérogare.

import { e, dt, pluriel, calme } from './outils.js';

const PAR_PAGE = 6;
const LETTRES = 'ABCDEFGHIJKLMNOPRSTUV0123456789';
const COLONNES = [['heure', 5], ['ville', 9], ['numero', 6]];
const auHasard = () => LETTRES[Math.floor(Math.random() * LETTRES.length)];

const clapets = (nom, taille) => `<span class="clapets ${nom}" aria-hidden="true">${'<i></i>'.repeat(taille)}</span>`;

export function creerTableau(zone, adresse) {
  let vols = []; let voyageurs = 2; let page = 0; let minuterie = 0; let vu = false;
  zone.innerHTML = `<div class="tableau-tete"><div><h2>Départs de Tunis</h2><p class="tableau-jour"></p></div><button type="button" class="suite" hidden></button></div>
    <ol class="vols">${`<li hidden>${COLONNES.map(([n, t]) => clapets(n, t)).join('')}<a></a><span class="detail"></span><span class="tarif"></span></li>`.repeat(PAR_PAGE)}</ol>
    <p class="tableau-vide" role="status">Lecture des vols.</p>`;
  const lignes = [...zone.querySelectorAll('.vols li')]; const suite = zone.querySelector('.suite');

  /** Chaque clapet passe par quelques lettres avant de s'arrêter sur la bonne, de gauche à droite. */
  const tourner = (cases) => {
    clearInterval(minuterie);
    if (calme() || !vu) { cases.forEach((c) => { c.i.textContent = c.lettre; }); return; }
    let tour = 0;
    minuterie = setInterval(() => {
      tour++; let reste = false;
      for (const c of cases) {
        if (tour < c.debut || tour > c.fin) { reste = reste || tour < c.debut; continue; }
        c.i.textContent = tour === c.fin ? c.lettre : auHasard();
        c.i.classList.toggle('tourne', tour < c.fin);
        reste = reste || tour < c.fin;
      }
      if (!reste) clearInterval(minuterie);
    }, 48);
  };

  const montrer = () => {
    const pages = Math.ceil(vols.length / PAR_PAGE); page = pages ? page % pages : 0;
    const visibles = vols.slice(page * PAR_PAGE, (page + 1) * PAR_PAGE); const cases = [];
    lignes.forEach((li, n) => {
      const v = visibles[n]; li.hidden = !v;
      if (!v) return;
      const textes = { heure: v.heureDepart, ville: v.ville.toUpperCase(), numero: v.numero };
      let rang = 0;
      COLONNES.forEach(([nom, taille]) => {
        const mot = String(textes[nom]).padEnd(taille).slice(0, taille);
        li.querySelectorAll(`.${nom} i`).forEach((i, k) => {
          const debut = 1 + n * 2 + Math.floor(rang++ / 2);
          cases.push({ i, lettre: mot[k], debut, fin: debut + (mot[k] === ' ' && i.textContent.trim() === '' ? 0 : 5) });
        });
      });
      const lien = li.querySelector('a'); lien.href = adresse(v.ville);
      lien.innerHTML = `<span class="invisible">${e(v.heureDepart)}, ${e(v.ville)}, vol ${e(v.numero)}</span>`;
      li.querySelector('.detail').innerHTML = `${e(v.compagnie)}<small>${v.escales ? pluriel(v.escales, 'escale') : 'direct'}, arrivée ${e(v.heureArrivee)}</small>`;
      li.querySelector('.tarif').innerHTML = `${dt(v.montant / voyageurs)}<small>${v.places <= 5 ? `plus que ${pluriel(v.places, 'place')}` : 'par personne'}</small>`;
    });
    suite.hidden = pages < 2;
    suite.textContent = page + 1 < pages ? 'Vols suivants' : 'Revenir aux premiers';
    tourner(cases);
  };
  suite.addEventListener('click', () => { page++; montrer(); });

  // Les clapets ne tournent que lorsque le tableau est sous les yeux
  const vigie = new IntersectionObserver((r) => { if (r.some((x) => x.isIntersecting)) { vigie.disconnect(); vu = true; if (vols.length) montrer(); } }, { threshold: 0.25 });
  vigie.observe(zone);

  return {
    /** liste null : vol-service n'a pas répondu. */
    remplir(liste, jour, nombre) {
      voyageurs = nombre; page = 0; vols = [...(liste || [])].sort((a, b) => a.heureDepart.localeCompare(b.heureDepart));
      zone.querySelector('.tableau-jour').textContent = `${new Date(`${jour}T00:00:00`).toLocaleDateString('fr-FR', { weekday: 'long', day: 'numeric', month: 'long' })}, ${pluriel(vols.length, 'vol')}`;
      const vide = zone.querySelector('.tableau-vide'); vide.hidden = vols.length > 0;
      vide.textContent = liste ? 'Tous les vols sont complets ce jour-là. Essayez une autre date.' : 'Le service des vols ne répond pas. Réessayez dans un instant.';
      montrer();
    },
    detruire() { clearInterval(minuterie); vigie.disconnect(); },
  };
}
