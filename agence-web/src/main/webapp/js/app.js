// Point d'entrée : relie l'adresse de la page (#/...) à un écran.

import { accueil, composer, payer, suivre, mesVoyages, facture } from './ecrans.js';
import { destinations, destination } from './destinations.js';
import { carnet } from './carnet.js';
import { messages, compte, compterMessages } from './espace.js';
import { chiffres } from './chiffres.js';
import { catalogue } from './catalogue.js';
import { agence } from './agence.js';
import { regie } from './regie.js';
import { afficherCompte } from './compte.js';
import { installerCoulisses } from './coulisses.js';
import { marque } from './dessins.js';

const ROUTES = [
  [/^#\/composer$/, composer],
  [/^#\/destinations$/, destinations],
  [/^#\/destinations\/([^/]+)$/, destination],
  [/^#\/voyages\/(\d+)\/carnet$/, carnet],
  [/^#\/messages$/, messages],
  [/^#\/compte$/, compte],
  [/^#\/agence\/chiffres$/, chiffres],
  [/^#\/agence\/catalogue$/, catalogue],
  [/^#\/payer$/, payer],
  [/^#\/voyages\/(\d+)$/, suivre],
  [/^#\/voyages\/(\d+)\/facture$/, facture],
  [/^#\/mes-voyages$/, mesVoyages],
  [/^#\/agence$/, agence],
  [/^#\/regie$/, regie],
];

function introuvable(main) {
  main.innerHTML = '<div class="page"><h1>Cette porte ne mène nulle part</h1><p class="chapeau">L\'adresse est incomplète ou n\'existe plus.</p><p class="gestes"><a class="principal" href="#/">Revenir à l\'accueil</a> <a class="secondaire" href="#/destinations">Voir les destinations</a></p></div>';
}

/** L'en-tête montre où l'on est. */
function situer() {
  document.querySelectorAll('.entete nav > a').forEach((a) => {
    const h = a.getAttribute('href');
    if (location.hash === h || location.hash.startsWith(`${h}/`)) a.setAttribute('aria-current', 'page'); else a.removeAttribute('aria-current');
  });
}

let nettoyer = null; let passage = 0;

async function afficher(premier) {
  const moi = ++passage;
  if (typeof nettoyer === 'function') nettoyer();
  nettoyer = null;
  const ancien = document.getElementById('contenu');
  const main = ancien.cloneNode(false);
  ancien.replaceWith(main);
  scrollTo(0, 0); situer(); compterMessages();
  let ecran = /^(#\/?)?$/.test(location.hash) ? accueil : introuvable; let arguments_ = [];
  for (const [motif, f] of ROUTES) {
    const m = location.hash.match(motif);
    if (m) { ecran = f; arguments_ = m.slice(1); }
  }
  const fin = await ecran(main, ...arguments_);
  if (moi === passage) nettoyer = fin; else if (typeof fin === 'function') fin();
  if (!premier && moi === passage) main.focus({ preventScroll: true });
}

document.getElementById('marque').innerHTML = marque();
document.querySelector('.evitement').addEventListener('click', (ev) => { ev.preventDefault(); document.getElementById('contenu').focus(); });
installerCoulisses();
afficherCompte();
addEventListener('hashchange', () => afficher(false));
afficher(true);
setInterval(() => compterMessages(), 20000);
