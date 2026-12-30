// Franchir une porte : elle s'ouvre, on marche vers elle, on passe le seuil, puis on ressort dans la ville,
// face à la grande porte de sa page.
//
// Pour rester fluide, rien n'est redessiné pendant la marche : la porte est peinte à l'avance dans des <canvas>
// (dès que le curseur l'approche), puis la carte graphique ne fait que les déplacer et les agrandir.

import { attendre, calme } from './outils.js';

const MARCHE = 1350; const FLANERIE = 1800; const RETOUR = 1150;
// Dans le dessin (200 x 300), le point visé et les demi-mesures de l'ouverture autour de lui
const VISEE = { x: 100, y: 170 }; const DEMI = { l: 72, h: 124 };
const LOIN = 2; const PRES = 5; // Pixels peints par unité du dessin : une version pour chaque distance
const OUVERT = 101; const GRAND_OUVERT = 118;

let rideau = null;
let enChemin = false; // Un double clic ne doit pas franchir la porte deux fois
let prete = null; // { porte, scene } : la dernière porte approchée

const fenetre = () => ({ l: document.documentElement.clientWidth, h: innerHeight });
const milieu = (r) => ({ x: r.left + (r.width * VISEE.x) / 200, y: r.top + (r.height * VISEE.y) / 300, echelle: r.width / 200 });
const ecran = () => { const { l, h } = fenetre(); return { x: l / 2, y: h / 2, echelle: Math.max(l / 2 / DEMI.l, h / 2 / DEMI.h) * 1.15 }; };
const poser = (p) => `translate(${p.x - VISEE.x * p.echelle}px, ${p.y - VISEE.y * p.echelle}px) scale(${p.echelle})`;
const doux = (t) => (1 - Math.cos(Math.PI * t)) / 2;
const entre = (t, a, b) => Math.min(1, Math.max(0, (t - a) / (b - a)));

/** Où l'on se trouve entre a et b. On s'aligne d'abord sur la porte, et l'échelle grandit comme en marchant. */
const position = (a, b, t) => {
  const p = doux(t); const cap = doux(entre(t, 0, 0.8));
  return { x: a.x + (b.x - a.x) * cap, y: a.y + (b.y - a.y) * cap, echelle: a.echelle * (b.echelle / a.echelle) ** p };
};
const images = (n, f) => Array.from({ length: n + 1 }, (_, i) => ({ offset: i / n, ...f(i / n) }));

const deuxImages = () => new Promise((r) => { requestAnimationFrame(() => requestAnimationFrame(r)); });

// ---------- Peindre la porte ----------

async function charger(svg) {
  const copie = svg.cloneNode(true); const { width, height } = svg.viewBox.baseVal;
  copie.setAttribute('xmlns', 'http://www.w3.org/2000/svg'); copie.setAttribute('width', width); copie.setAttribute('height', height);
  const image = new Image();
  image.src = `data:image/svg+xml;charset=utf-8,${encodeURIComponent(copie.outerHTML)}`;
  await image.decode();
  return { image, l: width, h: height };
}

function peindre({ image, l, h }, pas, classe, zone = { x: 0, y: 0, l, h }) {
  const toile = document.createElement('canvas');
  toile.className = classe; toile.width = Math.round(zone.l * pas); toile.height = Math.round(zone.h * pas);
  const c = toile.getContext('2d', { willReadFrequently: true });
  c.setTransform(toile.width / zone.l, 0, 0, toile.height / zone.h, 0, 0);
  c.drawImage(image, -zone.x, -zone.y, l, h);
  return toile;
}

/** La porte en 200 x 300 unités : l'encadrement, la ville, les deux battants, dessinés pour une distance donnée. */
function plan(pieces, pas, classe) {
  const [cadre, ville, gauche, droite] = pieces;
  const p = document.createElement('div'); p.className = `plan ${classe}`;
  const baie = document.createElement('div'); baie.className = 'plan-baie';
  baie.append(peindre(ville, pas, 'plan-ville'), peindre(gauche, pas, 'plan-battant gauche'), peindre(droite, pas, 'plan-battant droite'));
  p.append(peindre(cadre, pas, 'plan-cadre'), baie);
  return p;
}

/** Un voile rond, peint une fois : un dégradé CSS plein écran se paierait à la première image. */
function voile(classe, centre, bord, debut, fin) {
  const toile = document.createElement('canvas'); toile.className = classe; toile.width = 256; toile.height = 256;
  const c = toile.getContext('2d', { willReadFrequently: true }); const d = c.createRadialGradient(128, 128, debut, 128, 128, fin);
  d.addColorStop(0, centre); d.addColorStop(1, bord); c.fillStyle = d; c.fillRect(0, 0, 256, 256);
  return toile;
}

async function construire(porte, valable) {
  const pieces = await Promise.all(['.cadre', '.embrasure .vue', '.battant.gauche', '.battant.droite'].map((s) => charger(porte.querySelector(s))));
  const scene = document.createElement('div'); scene.className = 'scene';
  scene.innerHTML = '<div class="sol"></div><div class="marche-seuil"></div>';
  scene.append(plan(pieces, LOIN, 'loin'));
  await attendre(0); if (!valable()) return null; // On rend la main entre deux peintures : le survol reste fluide
  scene.append(plan(pieces, PRES, 'pres'));
  await attendre(0); if (!valable()) { liberer(scene); return null; }
  // Quand la ville remplit l'écran, une dernière image à la définition exacte de la fenêtre
  const { l, h } = fenetre(); const { echelle } = ecran();
  const zone = { l: Math.min(200, l / echelle), h: Math.min(300, h / echelle) };
  zone.x = VISEE.x - zone.l / 2; zone.y = VISEE.y - zone.h / 2;
  const net = peindre(pieces[1], echelle, 'net', zone);
  Object.assign(net.style, { left: `${zone.x}px`, top: `${zone.y}px`, width: `${zone.l}px`, height: `${zone.h}px` });
  scene.append(net);
  // Posée en minuscule dans un coin, presque invisible : ses images rejoignent la carte graphique avant le clic
  const attente = document.createElement('div'); attente.className = 'en-attente'; attente.setAttribute('aria-hidden', 'true');
  attente.append(scene, voile('ombre', 'rgba(14, 44, 98, 0)', 'rgba(14, 44, 98, .95)', 60, 185), voile('lumiere', 'rgba(255, 246, 220, 1)', 'rgba(255, 246, 220, 0)', 0, 118));
  document.querySelectorAll('.en-attente').forEach(liberer);
  document.body.append(attente);
  await deuxImages();
  return scene;
}

/** Rend tout de suite la mémoire des images, sans attendre le ramasse-miettes. */
function liberer(element) {
  element.querySelectorAll('canvas').forEach((c) => { c.width = 0; c.height = 0; });
  element.remove();
}

/** Une seule porte est prête à la fois : la dernière approchée. */
function preparer(porte) {
  if (calme() || rideau || !porte.querySelector('.embrasure .vue')) return null;
  if (prete?.porte !== porte || prete.largeur !== innerWidth || prete.hauteur !== innerHeight) {
    const mienne = { porte, largeur: innerWidth, hauteur: innerHeight }; prete = mienne;
    mienne.scene = construire(porte, () => prete === mienne);
  }
  return prete.scene;
}

const COULEURS = ['#C2256F', '#D93B86', '#E45C9C'];
const petales = () => Array.from({ length: 14 }, (_, i) => {
  const angle = i * 2.4; const loin = 62 + (i % 4) * 14;
  return `<svg class="petale" viewBox="-10 -16 20 18" style="--x:${(Math.cos(angle) * loin).toFixed(0)}vmax;--y:${(Math.sin(angle) * loin).toFixed(0)}vmax;--r:${120 + i * 53}deg;--d:${330 + i * 45}ms"><path d="M0 0Q-10 -5 0 -15Q10 -5 0 0Z" fill="${COULEURS[i % 3]}"/></svg>`;
}).join('');

/** L'angle d'un battant à cet instant, même au milieu de son mouvement. */
function angle(battant) {
  const m = getComputedStyle(battant).transform.match(/matrix3d\((.+)\)/)?.[1].split(',').map(Number);
  return m ? Math.abs(Math.atan2(m[2], m[0]) * 180 / Math.PI) : 0;
}

function tourner(scene, de, a, options) {
  return [...scene.querySelectorAll('.plan-battant')].map((b) => {
    const sens = b.classList.contains('gauche') ? -1 : 1;
    return b.animate([{ transform: `rotateY(${sens * de}deg)` }, { transform: `rotateY(${sens * a}deg)` }], { fill: 'forwards', ...options });
  });
}

function retirer() {
  if (rideau) liberer(rideau);
  rideau = null; prete = null; enChemin = false;
  document.querySelectorAll('.en-attente').forEach(liberer); document.querySelector('.franchie')?.classList.remove('franchie'); document.querySelector('.en-arrivee')?.classList.remove('en-arrivee');
  document.body.classList.remove('en-passage');
}

// ---------- L'aller ----------

/** Entre dans la ville par la porte cliquée, puis change d'adresse. */
export async function entrer(porte, ville, adresse) {
  if (rideau || enChemin) return;
  if (calme() || !porte.querySelector('.embrasure .vue')) { location.hash = adresse; return; }
  const depuis = location.hash;
  enChemin = true;
  let scene;
  try { scene = await preparer(porte); } catch { enChemin = false; location.hash = adresse; return; }
  if (!scene?.isConnected || location.hash !== depuis || !porte.isConnected) {
    enChemin = false; prete = null;
    if (porte.isConnected && location.hash === depuis) location.hash = adresse; // Images indisponibles : le lien marche quand même
    return;
  }

  const a = milieu(porte.querySelector('.embrasure').getBoundingClientRect()); const b = ecran();
  const depart = angle(porte.querySelector('.battant'));
  rideau = document.createElement('div');
  rideau.className = 'rideau'; rideau.dataset.ville = ville; rideau.setAttribute('aria-hidden', 'true');
  rideau.innerHTML = `<div class="mur-blanc"></div><div class="envol" style="left:${a.x}px;top:${a.y}px">${petales()}</div>`;
  const attente = scene.parentNode;
  rideau.firstChild.after(...attente.childNodes); attente.remove();
  scene.classList.toggle('sur-nuit', Boolean(porte.closest('.mur')));
  scene.style.transform = poser(a);
  document.body.classList.add('en-passage');

  // La marche, puis une flânerie très lente : l'image vit encore pendant que la page de la ville se prépare
  const total = MARCHE + FLANERIE; const fin = { duration: MARCHE, fill: 'both' };
  const pas = images(60, (t) => ({ transform: poser(position(a, b, t)) }));
  const enMouvement = [];
  enMouvement.push(scene.animate([...pas.map((k) => ({ ...k, offset: (k.offset * MARCHE) / total })), { offset: 1, transform: poser({ ...b, echelle: b.echelle * 1.07 }) }], { duration: total, fill: 'both' }));
  const fondu = (selecteur, cles) => rideau.querySelectorAll(selecteur).forEach((x) => enMouvement.push(x.animate(cles, fin)));
  // La page s'efface sans bouger : seule la porte vient vers nous
  fondu('.mur-blanc', [{ opacity: 0 }, { opacity: 1, offset: 0.27 }, { opacity: 1 }]);
  fondu('.sol, .marche-seuil', [{ opacity: 0 }, { opacity: 0, offset: 0.08 }, { opacity: 1, offset: 0.3 }, { opacity: 1 }]);
  fondu('.pres', images(60, (t) => ({ opacity: entre(position(a, b, t).echelle, LOIN * 0.9, LOIN * 1.5) })));
  fondu('.net', images(60, (t) => ({ opacity: entre(position(a, b, t).echelle, PRES * 0.8, PRES * 1.15) })));
  fondu('.ombre', [{ opacity: 0 }, { opacity: 0, offset: 0.42 }, { opacity: 0.55, offset: 0.68 }, { opacity: 0 }]);
  fondu('.lumiere', [{ opacity: 0 }, { opacity: 0, offset: 0.5 }, { opacity: 0.6, offset: 0.85 }, { opacity: 0.25 }]);
  enMouvement.push(...tourner(scene, depart, OUVERT, { duration: 620 * (1 - depart / 140), easing: 'cubic-bezier(.35, .1, .25, 1)' }));
  scene.querySelectorAll('.plan-battant').forEach((x) => {
    const sens = x.classList.contains('gauche') ? -1 : 1;
    enMouvement.push(x.animate([{ transform: `rotateY(${sens * OUVERT}deg)` }, { transform: `rotateY(${sens * GRAND_OUVERT}deg)` }], { delay: 640, duration: MARCHE - 640, easing: 'ease-in', fill: 'forwards' }));
  });

  // Tout est posé à l'arrêt, identique à la page. On ne part qu'une fois cette première image affichée : aucun à-coup
  const mouvements = enMouvement;
  mouvements.forEach((x) => { x.pause(); x.currentTime = 0; });
  document.body.append(rideau);
  await deuxImages();
  porte.classList.add('franchie');
  mouvements.forEach((x) => x.play()); rideau.classList.add('en-marche');

  await attendre(MARCHE);
  if (location.hash !== depuis) { retirer(); return; }
  const mien = rideau;
  location.hash = adresse;
  // Si la page de la ville n'arrive pas, le rideau ne reste jamais
  setTimeout(() => { if (rideau === mien && !mien.classList.contains('sortie')) retirer(); }, 2500);
}

// ---------- L'arrivée ----------

/** Sur la page de la ville : on recule jusqu'à retrouver la porte entière, exactement à la place de la grande porte. */
export async function arriver(main, ville) {
  if (!rideau || rideau.dataset.ville !== ville) { retirer(); return; }
  const mien = rideau; const scene = mien.querySelector('.scene');
  mien.classList.add('sortie'); main.classList.add('en-arrivee');
  // La page se dessine derrière l'image avant que l'on bouge
  await deuxImages();
  await attendre(120);
  const embrasure = main.querySelector('.grande-porte .embrasure');
  if (rideau !== mien || !embrasure) { if (rideau === mien) retirer(); return; }
  const m = new DOMMatrix(getComputedStyle(scene).transform);
  const ici = { x: m.e + VISEE.x * m.a, y: m.f + VISEE.y * m.a, echelle: m.a }; const la = milieu(embrasure.getBoundingClientRect());
  // Le même trajet que l'aller, parcouru à l'envers
  const place = (t) => position(la, ici, 1 - t);
  const fin = { duration: RETOUR, fill: 'both' };
  scene.classList.remove('sur-nuit');
  main.classList.replace('en-arrivee', 'arrivee');
  const marche = scene.animate(images(60, (t) => ({ transform: poser(place(t)) })), fin);
  const fondu = (selecteur, cles) => mien.querySelectorAll(selecteur).forEach((x) => x.animate(cles, fin));
  fondu('.net', images(60, (t) => ({ opacity: entre(place(t).echelle, PRES * 0.8, PRES * 1.15) })));
  fondu('.pres', images(60, (t) => ({ opacity: entre(place(t).echelle, LOIN * 0.9, LOIN * 1.5) })));
  fondu('.mur-blanc, .sol', [{ opacity: 1 }, { opacity: 1, offset: 0.5 }, { opacity: 0, offset: 0.82 }, { opacity: 0 }]);
  fondu('.marche-seuil', [{ opacity: 0 }, { opacity: 0 }]);
  fondu('.lumiere', [{ opacity: 0.25 }, { opacity: 0, offset: 0.4 }, { opacity: 0 }]);
  tourner(scene, GRAND_OUVERT, OUVERT, { ...fin, easing: 'ease-out' });
  await marche.finished.catch(() => {});
  main.classList.add('arrive');
  if (rideau === mien) retirer();
}

/** Une porte est un vrai lien : l'animation ne remplace que le clic simple. */
export function installerPortes(zone) {
  let minuterie = 0;
  const approcher = (delai) => (ev) => {
    const porte = ev.target.closest?.('a.porte'); clearTimeout(minuterie);
    // Un curseur qui ne fait que passer ne prépare rien
    if (porte && !enChemin) minuterie = setTimeout(() => { if (porte.isConnected && !enChemin) preparer(porte)?.catch(() => { prete = null; }); }, delai);
  };
  zone.addEventListener('pointerover', approcher(110)); zone.addEventListener('focusin', approcher(110)); zone.addEventListener('pointerdown', approcher(0));
  zone.addEventListener('click', (ev) => {
    const porte = ev.target.closest('a.porte');
    if (!porte || ev.ctrlKey || ev.metaKey || ev.shiftKey || ev.altKey) return;
    ev.preventDefault();
    entrer(porte, porte.dataset.ville, porte.getAttribute('href'));
  });
}
