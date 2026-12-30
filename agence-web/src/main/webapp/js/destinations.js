// Les destinations : trouver une ville avec un budget, puis la découvrir.

import { api, TYPES } from './api.js';
import { etat, garder, nomOffre } from './ecrans.js';
import { arriver, installerPortes } from './passage.js';
import { definirContexte } from './coulisses.js';
import { VILLES, porte, facade, icone } from './dessins.js';
import { e, dt, dansJours, pluriel, aVille, pourVille, versIso, annoncer, compter, calme } from './outils.js';

export const GUIDE = {
  Istanbul: { phrase: 'Un pied en Europe, un pied en Asie.', langue: 'turc', monnaie: 'livre turque', fuseau: 'Europe/Istanbul', gout: 'un simit chaud avec un verre de thé',
    lieux: [['Sainte-Sophie', 'Basilique au VIe siècle, mosquée aujourd\'hui, sous une immense coupole.'], ['Le Grand Bazar', 'Des milliers de boutiques sous un même toit, depuis le XVe siècle.'], ['Le Bosphore', 'Un ferry suffit pour passer d\'un continent à l\'autre.']] },
  Rome: { phrase: 'Vingt-huit siècles d\'histoire à chaque coin de rue.', langue: 'italien', monnaie: 'euro', fuseau: 'Europe/Rome', gout: 'des pâtes cacio e pepe',
    lieux: [['Le Colisée', 'Le plus grand amphithéâtre romain, inauguré en l\'an 80.'], ['La fontaine de Trevi', 'Une pièce jetée par-dessus l\'épaule promet de revenir.'], ['La chapelle Sixtine', 'Le plafond peint par Michel-Ange entre 1508 et 1512.']] },
  Paris: { phrase: 'La ville se visite à pied, un croissant à la main.', langue: 'français', monnaie: 'euro', fuseau: 'Europe/Paris', gout: 'un croissant au comptoir',
    lieux: [['La tour Eiffel', '330 mètres de fer, montés pour l\'Exposition de 1889.'], ['Le Louvre', 'La Joconde vous attend sous la pyramide de verre.'], ['Montmartre', 'Des escaliers, des peintres, et Paris vu d\'en haut.']] },
  Marrakech: { phrase: 'La ville rouge, entre les palmiers et l\'Atlas.', langue: 'arabe et amazighe', monnaie: 'dirham marocain', fuseau: 'Africa/Casablanca', gout: 'une tanjia cuite à la braise',
    lieux: [['Jemaa el-Fna', 'Conteurs, musiciens et grillades : la place s\'anime au coucher du soleil.'], ['Le jardin Majorelle', 'Un bleu devenu célèbre, au milieu des cactus et des bambous.'], ['La Koutoubia', 'Le minaret du XIIe siècle qui sert de repère à toute la ville.']] },
  Barcelone: { phrase: 'Gaudí d\'un côté, la plage de l\'autre.', langue: 'catalan et espagnol', monnaie: 'euro', fuseau: 'Europe/Madrid', gout: 'du pain frotté à la tomate',
    lieux: [['La Sagrada Família', 'Le chantier de Gaudí a commencé en 1882.'], ['Le parc Güell', 'Des mosaïques de toutes les couleurs, avec la mer au bout.'], ['La Barceloneta', 'L\'ancien quartier de pêcheurs et sa longue plage.']] },
  'Le Caire': { phrase: 'Le Nil, le désert et mille minarets.', langue: 'arabe', monnaie: 'livre égyptienne', fuseau: 'Africa/Cairo', gout: 'une assiette de koshari',
    lieux: [['Les pyramides de Gizeh', 'Kheops, Khephren et Mykérinos veillent depuis plus de 4 500 ans.'], ['Khan el-Khalili', 'Le grand souk, né au XIVe siècle, sent les épices et le cuivre.'], ['Le Nil en felouque', 'Une voile, le vent du nord et la ville qui s\'éloigne.']] },
};
export const adresse = (ville) => `#/destinations/${encodeURIComponent(ville)}`;
const NOMS = Object.keys(VILLES);

// ---------- Trouver la meilleure composition pour une somme ----------

const RANG_VOITURE = { Citadine: 0, Compacte: 1, Familiale: 2, SUV: 3 };
const confort = ([vol, hotel, voiture]) => hotel.etoiles * 10 - vol.escales * 6 + (RANG_VOITURE[voiture.categorie] || 0);

/** Toutes les compositions vol + hôtel + voiture d'une ville, de la moins chère à la plus chère. */
export function compositions(offres) {
  const liste = [];
  for (const vol of offres.VOL) for (const hotel of offres.HOTEL) for (const voiture of offres.VOITURE) {
    liste.push({ pieces: [vol, hotel, voiture], prix: vol.montant + hotel.montant + voiture.montant });
  }
  return liste.sort((a, b) => a.prix - b.prix);
}
/** La plus confortable sous le budget ; à confort égal, la moins chère. */
const meilleure = (liste, budget) => liste.filter((c) => c.prix <= budget).reduce((m, c) => (!m || confort(c.pieces) > confort(m.pieces) ? c : m), null);

async function offresDe(ville) {
  const listes = await Promise.all(TYPES.map((t) => api.offres(t, { ...etat, ville })));
  return Object.fromEntries(TYPES.map((t, i) => [t, listes[i]]));
}

function composerAvec(ville, composition) {
  Object.assign(etat, { ville, choix: composition ? Object.fromEntries(TYPES.map((t, i) => [t, composition.pieces[i].id])) : {} });
  garder(); location.hash = '#/composer';
}

/** Garde les dates du formulaire si elles sont possibles. Un départ après le retour décale le retour. */
export function enregistrerDates(form, champ) {
  if (champ.name === 'debut' && form.debut.value && form.fin.value <= form.debut.value) {
    const d = new Date(`${form.debut.value}T00:00:00`); d.setDate(d.getDate() + 4); form.fin.value = versIso(d);
  }
  const erreur = !form.debut.value || !form.fin.value ? 'Indiquez vos deux dates.' : form.debut.value < dansJours(0) ? 'La date de départ est déjà passée.' : form.fin.value <= form.debut.value ? 'Le retour doit être après le départ.' : '';
  form.querySelector('.erreur').textContent = erreur;
  if (erreur) return false;
  Object.assign(etat, { debut: form.debut.value, fin: form.fin.value, voyageurs: Number(form.voyageurs.value), choix: {} });
  garder();
  return true;
}

const contenu = (c) => `<ul class="contenu">${TYPES.map((t, i) => `<li>${icone(t)}<span>${e(nomOffre(t, c.pieces[i]))}${t === 'HOTEL' ? `, ${pluriel(c.pieces[i].etoiles, 'étoile')}` : t === 'VOL' ? `, ${c.pieces[i].escales ? pluriel(c.pieces[i].escales, 'escale') : 'direct'}` : ''}</span></li>`).join('')}</ul>`;

export async function destinations(main) {
  definirContexte(null);
  let budget = Number(sessionStorage.getItem('rihla-budget')) || 2500;
  main.innerHTML = `<div class="page budget"><h1>Quelles portes ouvre votre budget ?</h1>
    <p class="chapeau">Vol, hôtel et voiture compris, pour tous les voyageurs.</p>
    <form class="reglages" novalidate>
      <label class="curseur" for="budget">Budget total <output id="somme">${dt(budget)}</output><input type="range" id="budget" min="1000" max="7000" step="50" value="${budget}"></label>
      <label>Départ<input type="date" name="debut" min="${dansJours(1)}" value="${etat.debut}" required></label>
      <label>Retour<input type="date" name="fin" value="${etat.fin}" required></label>
      <label>Voyageurs<select name="voyageurs">${[1, 2, 3, 4, 5, 6, 7].map((n) => `<option ${n === etat.voyageurs ? 'selected' : ''}>${n}</option>`).join('')}</select></label>
      <p class="erreur" role="alert"></p></form>
    <div class="portes">${NOMS.map((v, i) => `<a class="porte" href="${adresse(v)}" data-ville="${v}">${porte(v, i)}<span class="plaque"><strong>${v}</strong><span>Calcul en cours</span></span></a>`).join('')}</div>
    <div class="palier" aria-hidden="true"></div>
    <section class="propositions" aria-live="polite"><h2></h2><ul></ul></section></div>`;
  const $ = (s) => main.querySelector(s);
  const form = $('form'); let parVille = {}; let demande = 0;

  const dessiner = () => {
    const trouvees = [];
    NOMS.forEach((ville) => {
      const p = main.querySelector(`.porte[data-ville="${ville}"]`); const liste = parVille[ville];
      const c = liste?.length && meilleure(liste, budget);
      p.classList.toggle('ouverte', Boolean(c));
      p.querySelector('.plaque span').textContent = !liste ? 'Service indisponible' : !liste.length ? 'Complet à ces dates' : c ? `dès ${dt(liste[0].prix)}` : `il manque ${dt(liste[0].prix - budget)}`;
      if (c) trouvees.push({ ville, c });
    });
    const panne = NOMS.every((ville) => !parVille[ville]);
    trouvees.sort((a, b) => confort(b.c.pieces) - confort(a.c.pieces) || a.c.prix - b.c.prix);
    $('.propositions h2').textContent = trouvees.length ? `Le plus confortable pour ${dt(budget)}` : panne ? 'Les prix sont indisponibles pour le moment' : 'Aucune porte ne s\'ouvre encore';
    $('.propositions ul').innerHTML = trouvees.length ? trouvees.map(({ ville, c }) => `<li class="proposition"><div><h3><a href="${adresse(ville)}">${e(ville)}</a></h3>${contenu(c)}</div>
      <p class="prix"><strong>${dt(c.prix)}</strong><small>il vous reste ${dt(budget - c.prix)}</small></p><button type="button" class="secondaire" data-composer="${ville}">Prendre ce voyage</button></li>`).join('')
      : `<li class="vide">${panne ? 'Un de nos partenaires ne répond pas. Réessayez dans un instant.' : 'Montez le budget, raccourcissez le séjour ou partez moins nombreux.'}</li>`;
  };
  const charger = async () => {
    const moi = ++demande;
    main.querySelectorAll('.plaque span').forEach((s) => { s.textContent = 'Calcul en cours'; });
    const r = await Promise.allSettled(NOMS.map(offresDe));
    if (moi !== demande || !form.isConnected) return;
    parVille = Object.fromEntries(NOMS.map((v, i) => [v, r[i].status === 'fulfilled' ? compositions(r[i].value) : null]));
    dessiner();
  };
  $('#budget').addEventListener('input', (ev) => {
    budget = Number(ev.target.value); sessionStorage.setItem('rihla-budget', budget);
    $('#somme').textContent = dt(budget); if (Object.keys(parVille).length) dessiner();
  });
  form.addEventListener('submit', (ev) => ev.preventDefault());
  form.addEventListener('change', (ev) => {
    if (ev.target.id === 'budget') return;
    if (enregistrerDates(form, ev.target)) charger();
  });
  $('.propositions').addEventListener('click', (ev) => {
    const ville = ev.target.dataset.composer;
    if (ville) composerAvec(ville, meilleure(parVille[ville], budget));
  });
  installerPortes($('.portes'));
  charger();
}

// ---------- La page d'une ville ----------

export async function destination(main, brut) {
  definirContexte(null);
  const ville = decodeURIComponent(brut); const g = GUIDE[ville];
  if (!g) { location.replace('#/destinations'); return undefined; }
  const i = NOMS.indexOf(ville); const avant = NOMS[(i + 5) % 6]; const apres = NOMS[(i + 1) % 6];
  main.innerHTML = `<div class="page ville"><div class="ville-tete"><div class="grande-porte porte">${porte(ville, i)}</div>
      <div><h1>${e(ville)}</h1><p class="phrase">${g.phrase}</p>
        <dl class="reperes"><div><dt>Pays</dt><dd>${VILLES[ville]}</dd></div><div><dt>Heure sur place</dt><dd id="heure"></dd></div><div><dt>Langue</dt><dd>${g.langue}</dd></div><div><dt>Monnaie</dt><dd>${g.monnaie}</dd></div><div><dt>À goûter</dt><dd>${g.gout}</dd></div></dl>
        <form class="dates-ville" novalidate><label>Départ<input type="date" name="debut" min="${dansJours(1)}" value="${etat.debut}"></label><label>Retour<input type="date" name="fin" value="${etat.fin}"></label>
          <label>Voyageurs<select name="voyageurs">${[1, 2, 3, 4, 5, 6, 7].map((n) => `<option ${n === etat.voyageurs ? 'selected' : ''}>${n}</option>`).join('')}</select></label><p class="erreur" role="alert"></p></form>
        <div id="offre-ville"><p class="attente">Calcul du prix pour vos dates.</p></div></div></div>
    <section class="etapes-ville"><h2>Trois arrêts à ne pas manquer</h2><ol>${g.lieux.map(([nom, texte], n) => `<li style="--n:${n}"><h3>${nom}</h3><p>${texte}</p></li>`).join('')}</ol></section>
    <section><h2>Où dormir</h2><ul class="hotels" id="hotels"><li class="attente">Recherche des hôtels libres.</li></ul></section>
    <nav class="voisines" aria-label="Autres destinations"><a href="${adresse(avant)}">${avant}</a><a href="#/destinations">Toutes les destinations</a><a href="${adresse(apres)}">${apres}</a></nav></div>`;
  const $ = (s) => main.querySelector(s);
  const passe = document.querySelector('.rideau');
  if (passe) $('.grande-porte').classList.add('ouverte', 'deja');
  const ouvrir = setTimeout(() => $('.grande-porte')?.classList.add('ouverte'), 250);
  arriver(main, ville);
  const horloge = () => { $('#heure').textContent = new Date().toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit', timeZone: g.fuseau }); };
  horloge(); const minuterie = setInterval(horloge, 10000);
  document.title = `${ville} | Rihla`;

  let demande = 0;
  const calculer = async () => {
    const moi = ++demande; let offres = null;
    try { offres = await offresDe(ville); } catch { /* un des trois services est absent */ }
    if (moi !== demande || !$('#offre-ville')) return;
    const liste = offres && compositions(offres);
    $('#offre-ville').innerHTML = `${liste?.length ? `<p class="des">Dès <strong>${dt(liste[0].prix)}</strong></p>${contenu(liste[0])}<p class="precision">Pour ${pluriel(etat.voyageurs, 'voyageur')}, vol, hôtel et voiture compris.</p>
        <p class="gestes"><button type="button" class="principal" id="prendre">Prendre ce voyage</button> <button type="button" class="secondaire" id="libre">Choisir moi-même</button></p>`
      : `<p>${offres ? 'Rien de complet à ces dates.' : 'Le prix ne peut pas être calculé pour le moment.'}</p><p class="gestes"><button type="button" class="secondaire" id="libre">Voir les offres pour ${e(pourVille(ville))}</button></p>`}`;
    if (liste?.length) compter($('.des strong'), liste[0].prix, dt, 700);
    $('#prendre')?.addEventListener('click', () => composerAvec(ville, liste[0]));
    $('#libre').addEventListener('click', () => composerAvec(ville, null));
    const hotels = offres ? [...offres.HOTEL].sort((a, b) => b.etoiles - a.etoiles || a.prixNuit - b.prixNuit) : [];
    $('#hotels').innerHTML = hotels.length ? hotels.map((h) => `<li>${facade(h)}<strong>${e(h.nom)}</strong><span>${pluriel(h.etoiles, 'étoile')}, ${e(h.quartier)}</span><small>${e(h.atouts)}</small><b>${dt(h.prixNuit)} la nuit</b></li>`).join('') : '<li class="vide">Aucun hôtel à montrer pour ces dates.</li>';
    annoncer(liste?.length ? `Un voyage ${aVille(ville)} commence à ${dt(liste[0].prix)}` : '');
  };
  const form = $('.dates-ville');
  form.addEventListener('submit', (ev) => ev.preventDefault());
  form.addEventListener('change', (ev) => { if (enregistrerDates(form, ev.target)) calculer(); });
  calculer();
  const visites = $('.etapes-ville'); let vigie = null;
  if (!calme()) {
    visites.classList.add('attend');
    vigie = new IntersectionObserver((vus) => { if (vus.some((x) => x.isIntersecting)) { vigie.disconnect(); visites.classList.remove('attend'); } }, { threshold: 0.35 });
    vigie.observe(visites);
  }
  return () => { vigie?.disconnect(); clearInterval(minuterie); clearTimeout(ouvrir); document.title = 'Rihla, agence de voyages'; };
}
