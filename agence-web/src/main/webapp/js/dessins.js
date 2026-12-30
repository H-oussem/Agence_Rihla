// Tous les dessins de l'interface sont du SVG écrit ici : aucune image à télécharger.

const ARCHE = 'M24 300V148.4A88 88 0 1 1 176 148.4V300Z';

let numero = 0;
const unique = (nom) => `${nom}-${++numero}`;

const cercle = (x, y, r, c, plus = '') => `<circle cx="${x}" cy="${y}" r="${r}" fill="${c}" ${plus}/>`;
const forme = (d, c, plus = '') => `<path d="${d}" fill="${c}" ${plus}/>`;
const trait = (d, c, e = 2) => `<path d="${d}" fill="none" stroke="${c}" stroke-width="${e}" stroke-linecap="round" stroke-linejoin="round"/>`;
const rect = (x, y, l, h, c, plus = '') => `<rect x="${x}" y="${y}" width="${l}" height="${h}" fill="${c}" ${plus}/>`;
const fenetreArc = (x, y, l, h, c) => forme(`M${x} ${y + h}V${y + l / 2}a${l / 2} ${l / 2} 0 0 1 ${l} 0V${y + h}Z`, c);
const serie = (n, f) => Array.from({ length: n }, (_, i) => f(i)).join('');

// ---------- Les six villes ----------

function minaretOttoman(x, y, h, c) {
  return forme(`M${x} ${y}l5 -26 5 26Z`, c) + rect(x, y, 10, h, c) + rect(x - 3, y + 26, 16, 4, c) + rect(x - 3, y + 58, 16, 4, c);
}

function palmier(x, y, h, tronc, feuille, e = 1) {
  const bras = [[-26, -4, -32, 14], [-22, -16, -30, -6], [-8, -24, -16, -24], [8, -24, 16, -24], [22, -16, 30, -6], [26, -4, 32, 14]];
  return trait(`M${x} ${y}q${4 * e} ${-h / 2} 0 ${-h}`, tronc, 5 * e)
    + bras.map(([a, b, c2, d]) => trait(`M${x} ${y - h}q${a * e * 0.6} ${b * e} ${c2 * e} ${d * e}`, feuille, 5 * e)).join('');
}

function pinParasol(x, y, h, l) {
  return trait(`M${x} ${y}v${-h}M${x} ${y - h * 0.55}l${-l * 0.28} ${-h * 0.4}M${x} ${y - h * 0.5}l${l * 0.28} ${-h * 0.42}`, '#5B3A2A', 4)
    + `<ellipse cx="${x}" cy="${y - h}" rx="${l / 2}" ry="${l * 0.17}" fill="#3F6B3C"/><ellipse cx="${x - l * 0.1}" cy="${y - h - l * 0.08}" rx="${l * 0.32}" ry="${l * 0.12}" fill="#58874B"/>`;
}

const SCENES = {
  Istanbul: () => rect(0, 0, 200, 300, '#F7B9A6') + rect(0, 96, 200, 60, '#FBD0B4') + rect(0, 140, 200, 40, '#FDE3C4')
    + cercle(134, 98, 30, '#FFF3DC')
    + forme('M0 190V168l18 -8 14 6 20 -12 26 10 22 -14 30 14 24 -8 22 10 24 -6V190Z', '#D98E93')
    + minaretOttoman(34, 92, 110, '#7A3E68') + minaretOttoman(156, 92, 110, '#7A3E68')
    + forme('M58 200V168a42 42 0 0 1 84 0V200Z', '#5C2B5C') + cercle(100, 121, 3.5, '#5C2B5C') + rect(98.6, 108, 2.8, 16, '#5C2B5C')
    + forme('M44 206V188a18 18 0 0 1 36 0V206ZM120 206V188a18 18 0 0 1 36 0V206Z', '#6B3563') + rect(40, 196, 120, 22, '#5C2B5C')
    + serie(6, (i) => fenetreArc(52 + i * 17, 199, 8, 16, '#F7B9A6'))
    + rect(0, 216, 200, 84, '#2F6F96') + rect(0, 216, 200, 9, '#4C8DB0')
    + serie(4, (i) => trait(`M${18 + i * 46} ${240 + (i % 2) * 13}h20`, '#7FB4CC', 2.5))
    + forme('M36 262h92l-12 19H50Z', '#FFF6E8') + rect(56, 246, 48, 16, '#FFF6E8') + rect(88, 230, 10, 17, '#C2256F')
    + serie(4, (i) => rect(61 + i * 11, 250, 6, 6, '#2F6F96')) + rect(36, 262, 92, 4, '#C2256F')
    + trait('M58 72q6 -7 11 0q5 -7 11 0M84 54q5 -5 8 0q4 -5 8 0', '#FFF6E8', 2.4),

  Rome: () => rect(0, 0, 200, 300, '#F9D98C') + rect(0, 120, 200, 80, '#FCE7B2') + cercle(58, 86, 26, '#FFF7E0')
    + forme('M0 196q40 -26 86 -14t114 -12V230H0Z', '#C9A15A')
    + forme('M30 236V140q0 -10 10 -12l44 -8q44 -2 62 22l24 16V236Z', '#C96F4A')
    + forme('M30 236V140q0 -10 10 -12l44 -8 4 116Z', '#D98259')
    + [146, 174, 202].map((y, r) => serie(7, (i) => (i > 5 && r === 0 ? '' : fenetreArc(37 + i * 18, y + (r === 0 ? 2 : 0), 11, 20, r === 2 ? '#6B2F2B' : '#7E3A31')))).join('')
    + rect(28, 168, 142, 3.5, '#E9A27B') + rect(28, 197, 142, 3.5, '#E9A27B') + rect(24, 226, 150, 12, '#A9553A')
    + rect(0, 236, 200, 64, '#7F9A4E') + forme('M0 262q60 -22 120 -6t80 -10V300H0Z', '#5F7F3E')
    + pinParasol(158, 268, 92, 78) + pinParasol(30, 282, 60, 60)
    + forme('M92 300q2 -30 14 -54l8 0q-6 26 0 54Z', '#EBD6A0'),

  Paris: () => rect(0, 0, 200, 300, '#C9CFEA') + rect(0, 110, 200, 90, '#E3DDF0') + cercle(148, 74, 20, '#FFF6E4')
    + forme('M20 92q0 -10 12 -10q4 -12 18 -8q12 -8 18 4q12 0 12 12Z', '#F4F2FA')
    + forme('M97 46h6l3 40 6 44 14 60 12 40h-20q-18 -30 -36 0H62l12 -40 14 -60 6 -44Z', '#3E4A7A')
    + forme('M92 134h16l6 30H86ZM84 176h32l4 16H80Z', '#C9CFEA') + rect(84, 126, 32, 6, '#2C3560') + rect(74, 166, 52, 7, '#2C3560') + rect(98.6, 24, 2.8, 26, '#2C3560')
    + serie(3, (i) => trait(`M${93 - i * 3.5} ${92 + i * 10}l${14 + i * 7} 10M${107 + i * 3.5} ${92 + i * 10}l${-14 - i * 7} 10`, '#8D97C4', 1.6))
    + forme('M0 300V214l10 -20h54l10 20V300Z', '#F3E7D3') + forme('M0 214l10 -20h54l10 20Z', '#5B6791') + rect(16, 178, 10, 18, '#D98259') + rect(46, 182, 8, 14, '#D98259')
    + forme('M126 300V206l10 -22h64V300Z', '#FBF1DF') + forme('M126 206l10 -22h64v22Z', '#4A5685') + rect(146, 166, 10, 20, '#D98259') + rect(176, 170, 10, 16, '#D98259')
    + serie(3, (i) => rect(8 + i * 22, 224, 11, 24, '#4A5685') + rect(6 + i * 22, 244, 15, 5, '#2C3560') + rect(8 + i * 22, 262, 11, 24, '#4A5685') + rect(6 + i * 22, 282, 15, 5, '#2C3560'))
    + serie(3, (i) => rect(136 + i * 22, 216, 11, 24, '#5B6791') + rect(134 + i * 22, 236, 15, 5, '#2C3560') + rect(136 + i * 22, 256, 11, 24, '#5B6791') + rect(134 + i * 22, 276, 15, 5, '#2C3560'))
    + serie(2, (i) => rect(20 + i * 24, 199, 9, 12, '#F7D98C')) + serie(2, (i) => rect(146 + i * 26, 189, 10, 13, '#F7D98C'))
    + rect(74, 262, 52, 38, '#8FA06A') + cercle(84, 260, 13, '#6E8650') + cercle(104, 256, 16, '#7E9759') + cercle(120, 262, 11, '#6E8650'),

  Marrakech: () => rect(0, 0, 200, 300, '#8FD0E0') + rect(0, 120, 200, 70, '#C2E6E6') + cercle(50, 70, 20, '#FFF6DC')
    + forme('M0 186l28 -34 20 18 32 -44 34 38 24 -22 34 30 28 -20V210H0Z', '#8C93BD')
    + forme('M80 126l-14 19 8 -2 6 5 8 -6 7 3ZM138 142l-10 9 7 0 6 3 8 -3ZM28 152l-9 11 8 -2 5 4 5 -3Z', '#FFFFFF')
    + forme('M84 236V98h36V236Z', '#D9774A') + rect(80, 92, 44, 8, '#B85A35') + serie(5, (i) => rect(81 + i * 9, 85, 5.5, 8, '#B85A35'))
    + rect(94, 66, 16, 26, '#D9774A') + forme('M92 68q10 -20 20 0Z', '#B85A35') + cercle(102, 52, 3, '#F2B92E') + cercle(102, 45, 2.2, '#F2B92E') + rect(101, 36, 2, 10, '#F2B92E')
    + fenetreArc(91, 112, 9, 22, '#7E3525') + fenetreArc(104, 112, 9, 22, '#7E3525') + rect(84, 142, 36, 6, '#2E8C8C') + fenetreArc(97, 160, 11, 24, '#7E3525')
    + forme('M0 300V222h20v-8h12v8h20v-8h12v8h20v-8h12v8h20v-8h12v8h20v-8h12v8h20v-8h12v8h8V300Z', '#C4623C') + rect(0, 232, 200, 5, '#A84E2E')
    + forme('M80 300v-34a20 20 0 1 1 40 0v34Z', '#7E3525') + trait('M76 300v-34a24 24 0 1 1 48 0v34', '#F0B28A', 4)
    + palmier(38, 268, 82, '#6B4630', '#2F7A4D') + palmier(168, 276, 104, '#6B4630', '#3B8A58') + palmier(150, 286, 60, '#6B4630', '#2F7A4D', 0.8),

  Barcelone: () => rect(0, 0, 200, 300, '#7CC4EC') + rect(0, 110, 200, 70, '#B7E0F2') + cercle(38, 78, 22, '#FFE9A8')
    + [[62, 86, 14], [82, 62, 16], [104, 58, 16], [126, 80, 14]].map(([x, y, l]) => forme(`M${x} 214Q${x + 1} ${y + 50} ${x + l / 2} ${y}Q${x + l - 1} ${y + 50} ${x + l} 214Z`, '#C98B5E')
      + serie(5, (i) => rect(x + l / 2 - 2, y + 40 + i * 17, 4, 9, '#7A4630', 'rx="2"')) + cercle(x + l / 2, y - 3, 4, '#E8553F') + cercle(x + l / 2, y - 10, 2.6, '#F2B92E')).join('')
    + forme('M56 230V196q24 -40 47 -46q24 6 47 46V230Z', '#A86B45') + cercle(103, 184, 9, '#F2D48A') + cercle(103, 184, 5, '#2F7FA8') + fenetreArc(78, 200, 12, 30, '#6B3A28') + fenetreArc(97, 204, 13, 26, '#6B3A28') + fenetreArc(117, 200, 12, 30, '#6B3A28')
    + rect(0, 226, 200, 24, '#2B7FB0') + trait('M12 236h22M58 240h18M146 235h26', '#7CC4EC', 2.4)
    + forme('M0 300V262q16 -18 34 0t34 0 34 0 34 0 34 0 34 0V300Z', '#F6F1E4')
    + serie(24, (i) => { const x = 4 + (i * 37) % 194; const y = 270 + (i * 13) % 26; return forme(`M${x} ${y}l9 -4 5 7 -8 6Z`, ['#E8553F', '#F2B92E', '#1F6FAE', '#3B8A58', '#C2256F'][i % 5]); })
    + trait('M172 262V206', '#5B3A2A', 4) + cercle(172, 196, 21, '#3B8A58') + cercle(164, 192, 4, '#F28B2E') + cercle(178, 186, 4, '#F28B2E') + cercle(178, 204, 4, '#F28B2E') + cercle(166, 206, 4, '#F28B2E'),

  'Le Caire': () => rect(0, 0, 200, 300, '#F39C63') + rect(0, 88, 200, 60, '#F8B677') + rect(0, 136, 200, 60, '#FBD193')
    + cercle(100, 108, 42, '#FFF0C9')
    + forme('M-20 212L58 112 136 212Z', '#C97F42') + forme('M58 112L136 212H84Z', '#9E5B30')
    + forme('M92 212L150 138 208 212Z', '#D9914F') + forme('M150 138L208 212H170Z', '#A9653A')
    + rect(0, 210, 200, 14, '#E2AE66') + rect(0, 222, 200, 78, '#2E7F8C') + rect(0, 222, 200, 7, '#57A3A8')
    + palmier(18, 224, 40, '#5B3A2A', '#2F6B45', 0.62) + palmier(182, 224, 48, '#5B3A2A', '#2F6B45', 0.7) + palmier(170, 226, 32, '#5B3A2A', '#3B7A4F', 0.55)
    + forme('M60 268h84q-6 16 -20 16H78q-14 0 -18 -16Z', '#6B3A28') + rect(60, 266, 84, 4, '#F6E7C8') + trait('M96 268V176', '#5B3A2A', 3)
    + forme('M98 172Q150 208 138 260H98Z', '#FFF7E6') + forme('M94 186Q70 220 72 260H94Z', '#F3DDB6') + trait('M84 180L134 262', '#8A5636', 2)
    + serie(4, (i) => trait(`M${14 + i * 48} ${288 - (i % 2) * 8}h22`, '#7FBDBE', 2.4)),
};

export const VILLES = {
  Istanbul: 'Turquie', Rome: 'Italie', Paris: 'France', Marrakech: 'Maroc', Barcelone: 'Espagne', 'Le Caire': 'Égypte',
};

/** La vue d'une ville, découpée en arche. */
export function vue(ville) {
  const id = unique('arche');
  return `<svg class="vue" viewBox="0 0 200 300" aria-hidden="true"><defs><clipPath id="${id}"><path d="${ARCHE}"/></clipPath></defs>
    <g clip-path="url(#${id})">${(SCENES[ville] || SCENES.Marrakech)()}</g></svg>`;
}

// ---------- Les portes de Sidi Bou Saïd ----------

function encadrement() {
  // Claveaux alternés autour de l'arc, puis jambages en pierre
  const angle = 210; const debut = -195; const n = 15; const r1 = 88; const r2 = 109;
  const p = (r, a) => `${(100 + r * Math.cos(a)).toFixed(1)} ${(104 + r * Math.sin(a)).toFixed(1)}`;
  let s = '';
  for (let i = 0; i < n; i++) {
    const a = (debut + (i * angle) / n) * Math.PI / 180; const b = (debut + ((i + 1) * angle) / n) * Math.PI / 180;
    s += forme(`M${p(r1, a)}A${r1} ${r1} 0 0 1 ${p(r1, b)}L${p(r2, b)}A${r2} ${r2} 0 0 0 ${p(r2, a)}Z`, i % 2 ? '#FFFFFF' : '#E3B752');
  }
  s += serie(5, (i) => rect(3, 148 + i * 30.4, 21, 30.4, i % 2 ? '#FFFFFF' : '#E3B752') + rect(176, 148 + i * 30.4, 21, 30.4, i % 2 ? '#FFFFFF' : '#E3B752'));
  return s;
}

const etoile = (x, y, r) => serie(16, (i) => { const a = i * Math.PI / 8; const d = i % 2 ? r * 0.55 : r; return cercle((x + d * Math.cos(a)).toFixed(1), (y + d * Math.sin(a)).toFixed(1), 1.7, '#0B2350'); });

const CLOUS = [
  () => etoile(62, 118, 22) + serie(9, (i) => cercle(38 + i * 6, 158, 1.7, '#0B2350') + cercle(38 + i * 6, 226, 1.7, '#0B2350')) + serie(7, (i) => cercle(62, 170 + i * 8, 1.7, '#0B2350') + cercle(38 + i * 4, 170 + i * 8, 1.7, '#0B2350') + cercle(86 - i * 4, 170 + i * 8, 1.7, '#0B2350')) + serie(6, (i) => cercle(38 + i * 9.6, 268, 2.6, '#0B2350')),
  () => serie(11, (i) => { const a = Math.PI + i * Math.PI / 10; return cercle((62 + 24 * Math.cos(a)).toFixed(1), (150 + 24 * Math.sin(a)).toFixed(1), 1.7, '#0B2350') + cercle((62 + 15 * Math.cos(a)).toFixed(1), (150 + 15 * Math.sin(a)).toFixed(1), 1.7, '#0B2350'); }) + serie(13, (i) => cercle(38, 154 + i * 9.6, 1.7, '#0B2350') + cercle(86, 154 + i * 9.6, 1.7, '#0B2350')) + etoile(62, 214, 18) + serie(6, (i) => cercle(38 + i * 9.6, 276, 2.4, '#0B2350')),
  () => serie(5, (i) => serie(5, (j) => cercle(40 + j * 11 + (i % 2) * 5.5, 96 + i * 11, 1.9, '#0B2350'))) + serie(9, (i) => { const a = i * Math.PI * 2 / 9; return cercle((62 + 20 * Math.cos(a)).toFixed(1), (196 + 20 * Math.sin(a)).toFixed(1), 2, '#0B2350'); }) + cercle(62, 196, 5, '#0B2350') + serie(9, (i) => cercle(38 + i * 6, 246, 1.7, '#0B2350') + cercle(38 + i * 6, 258, 1.7, '#0B2350')),
];

function battant(droite, motif, bleu) {
  const id = unique('battant');
  const clous = CLOUS[motif % CLOUS.length]();
  return `<svg class="battant ${droite ? 'droite' : 'gauche'}" viewBox="${droite ? 100 : 0} 0 100 300" aria-hidden="true">
    <defs><clipPath id="${id}"><path d="${ARCHE}"/></clipPath></defs>
    <g clip-path="url(#${id})">${rect(0, 0, 200, 300, bleu)}
      ${serie(9, (i) => rect(i * 25 - 1, 0, 1.4, 300, 'rgba(6,24,66,.28)'))}
      <g ${droite ? 'transform="matrix(-1 0 0 1 200 0)"' : ''}>${clous}${trait('M88 178a7 7 0 1 0 .1 0', '#F2C95A', 3)}</g>
      ${rect(98.8, 0, 2.4, 300, '#0B2350')}</g></svg>`;
}

const BLEUS = ['#1B5DB8', '#2A73C9', '#164C9C', '#2566BD', '#1A57AB', '#2F7BD0'];

/** Une porte fermée dont les battants s'ouvrent sur une ville. */
export function porte(ville, i) {
  return `<span class="baie">
      <svg class="cadre" viewBox="-10 -10 220 312" aria-hidden="true">${encadrement()}</svg>
      <span class="embrasure">${vue(ville)}${battant(false, i, BLEUS[i % 6])}${battant(true, i, BLEUS[i % 6])}</span>
    </span>`;
}

/** La branche de bougainvillier qui tombe du mur. */
export function bougainvillier() {
  const fleurs = []; let g = 7;
  const hasard = () => { g = (g * 16807) % 2147483647; return g / 2147483647; };
  const branches = [[420, 30, 290, 110, 170, 150], [420, 0, 340, 60, 300, 190], [420, 40, 380, 130, 392, 250]];
  const bois = branches.map(([x, y, a, b, c, d]) => trait(`M${x} ${y}Q${a} ${b} ${c} ${d}`, '#6B4A3A', 3)).join('');
  branches.forEach(([x, y, a, b, c, d]) => {
    for (let i = 0; i < 30; i++) {
      const t = 0.12 + 0.9 * hasard(); const u = 1 - t; const e = 34 * (1.1 - t * 0.6);
      fleurs.push([u * u * x + 2 * u * t * a + t * t * c + (hasard() - 0.5) * e, u * u * y + 2 * u * t * b + t * t * d + (hasard() - 0.4) * e, hasard()]);
    }
  });
  const dessin = fleurs.map(([x, y, h]) => {
    const t = `transform="translate(${x.toFixed(0)} ${y.toFixed(0)}) rotate(${(h * 360).toFixed(0)}) scale(${(0.75 + h * 0.6).toFixed(2)})"`;
    if (h < 0.24) return `<path ${t} d="M0 -9Q8 0 0 11Q-8 0 0 -9Z" fill="#4F7A3A"/>`;
    const c = ['#C2256F', '#D93B86', '#A81C5E', '#E45C9C'][Math.floor(h * 40) % 4];
    return `<g ${t}><path d="M0 0Q-10 -5 0 -15Q10 -5 0 0ZM0 0Q9 -7 14 6Q4 9 0 0ZM0 0Q-9 -7 -14 6Q-4 9 0 0Z" fill="${c}"/><circle r="1.8" fill="#FFF1C7"/></g>`;
  }).join('');
  return `<svg class="bougainvillier" viewBox="140 0 290 275" aria-hidden="true">${bois}${dessin}</svg>`;
}

/** Quelques pétales qui se détachent, chacun à son heure. */
export const petalesQuiTombent = () => `<span class="chute" aria-hidden="true">${[[22, 95, 1.5, 0], [58, 120, 4.6, 1], [80, 60, 7.4, 2], [40, 70, 10.2, 0]].map(([x, y, d, c]) => `<svg viewBox="-10 -16 20 18" style="--x:${x}%;--y:${y}px;--d:${d}s"><path d="M0 0Q-10 -5 0 -15Q10 -5 0 0Z" fill="${['#C2256F', '#D93B86', '#E45C9C'][c]}"/></svg>`).join('')}</span>`;

// ---------- Vol, hôtel, voiture ----------

/** Une façade : autant d'étages que d'étoiles, et des couleurs propres à chaque hôtel. */
export function facade(hotel) {
  const n = hotel.nom.split('').reduce((s, c) => (s * 31 + c.charCodeAt(0)) % 9973, 7);
  const [mur, ombre, volet] = [['#F6D9C4', '#E3B08C', '#1B5DB8'], ['#FBE8B8', '#EBC671', '#3B7A4F'], ['#DDE9F5', '#AFCBE6', '#164C9C'], ['#F3CFD8', '#DE9CB0', '#7A3E68'], ['#E6ECD2', '#C0CE97', '#B85A35']][n % 5];
  const etages = Math.max(2, Math.min(5, hotel.etoiles)); const h = 17; const haut = 104 - etages * h;
  const l = 62; const x = 29;
  let s = rect(0, 0, 120, 112, '#EAF2FB') + cercle(98, 22, 9, '#FFE3A1') + rect(0, 104, 120, 8, '#C9D8EA');
  s += rect(x, haut, l, etages * h, mur) + rect(x + l - 9, haut, 9, etages * h, ombre) + rect(x - 3, haut - 4, l + 6, 5, ombre);
  s += [() => forme(`M${x + 18} ${haut - 4}a13 13 0 0 1 26 0Z`, volet), () => serie(5, (i) => rect(x + 2 + i * 13, haut - 9, 6, 6, ombre)), () => forme(`M${x - 5} ${haut - 3}l9 -12h${l - 8}l9 12Z`, volet)][n % 3]();
  for (let e = 0; e < etages - 1; e++) {
    s += serie(4, (i) => fenetreArc(x + 5 + i * 13, haut + 4 + e * h, 7, 10, (n >> (e * 4 + i)) & 1 ? '#FFD978' : volet));
  }
  s += fenetreArc(x + 22, 104 - 15, 12, 15, '#5B3A2A') + rect(x + 16, 104 - 17, 24, 3, volet);
  s += trait(`M${x - 12} 104v-18`, '#5B3A2A', 2.4) + cercle(x - 12, 80, 9, '#5F8F4E') + cercle(x + l + 13, 98, 7, '#5F8F4E') + cercle(x + l + 15, 95, 2, '#D93B86') + cercle(x + l + 10, 99, 2, '#D93B86');
  return `<svg class="vignette" viewBox="0 0 120 112" aria-hidden="true">${s}</svg>`;
}

const roue = (x) => cercle(x, 78, 12, '#1E2B45') + cercle(x, 78, 5.5, '#DCE6F2');
const CARROSSERIES = {
  Citadine: ['#E8553F', 'M20 76V58q1 -8 10 -9l10 -1 11 -17q3 -4 9 -4h20q7 0 10 5l9 17q8 2 9 10v17Z', 'M47 48l8 -14q1 -2 5 -2h6v16ZM71 32h9q4 0 6 4l7 12H71Z'],
  Compacte: ['#2A73C9', 'M10 76V60q1 -8 12 -10l14 -3 14 -14q4 -4 10 -4h22q7 0 11 5l11 14q9 2 10 10v18Z', 'M43 47l12 -11q2 -2 6 -2h6v13ZM72 34h11q4 0 6 3l8 10H72Z'],
  SUV: ['#3B7A4F', 'M10 76V54q1 -7 9 -8l13 -2 9 -16q3 -5 9 -5h38q7 0 10 6l7 15q7 2 7 9v23Z', 'M39 44l8 -13q1 -3 5 -3h10v16ZM67 28h18q4 0 6 4l6 12H67Z'],
  Familiale: ['#E0A21B', 'M8 76V54q1 -7 9 -9l9 -2 14 -16q3 -4 9 -4h49q8 0 9 8l4 24v21Z', 'M35 43l11 -12q2 -3 5 -3h8v15ZM64 28h17v15H64ZM86 28h10q4 0 5 4l2 11H86Z'],
};

export function voiture(v) {
  const [c, corps, vitres] = CARROSSERIES[v.categorie] || CARROSSERIES.Compacte;
  const [arriere, avant] = { Citadine: [20, 103], Compacte: [10, 108], SUV: [10, 107], Familiale: [8, 107] }[v.categorie] || [10, 108];
  const feux = rect(avant - 5, 60, 7, 5, '#FFE3A1') + rect(arriere - 1, 60, 5, 6, '#B3262A');
  return `<svg class="vignette" viewBox="0 0 120 112" aria-hidden="true">${rect(0, 0, 120, 112, '#EAF2FB')}${forme('M0 74q30 -16 62 -8t58 -6V112H0Z', '#D3E1F1')}${rect(0, 88, 120, 24, '#C3D3E6')}${trait('M8 100h16M44 100h16M80 100h16', '#FFFFFF', 3)}
    ${forme(corps, c)}${forme(vitres, '#EAF6FF')}${feux}${roue(34)}${roue(92)}</svg>`;
}

export function avion() {
  return `<svg viewBox="0 0 48 48" aria-hidden="true"><path fill="currentColor" d="M45 24c0 1.900-2 3-5 3H29L19 43h-5l5-16H9l-4 6H2l2-9-2-9h3l4 6h10L14 5h5l10 16h11c3 0 5 1.100 5 3Z"/></svg>`;
}

export const ICONES = {
  DEPART: '<path d="M12 21s-7-6.200-7-11.500A7 7 0 0 1 19 9.500C19 14.800 12 21 12 21Z"/><circle cx="12" cy="9.500" r="2.400"/>',
  VOL: '<path d="M21.500 12c0 .9-1 1.500-2.500 1.500h-5L9.500 21H7l2.200-7.500H5L3.200 16H1.800l.9-4-.9-4h1.400L5 10.500h4.200L7 3h2.500L14 10.500h5c1.500 0 2.500.6 2.500 1.500Z"/>',
  HOTEL: '<path d="M4 21V10a8 8 0 0 1 16 0v11M2.500 21h19M9.500 21v-5a2.500 2.500 0 0 1 5 0v5M8.500 10.500h.01M15.500 10.500h.01M12 8h.01"/>',
  VOITURE: '<path d="M3 17v-4.500l2.200-1 2-4.700C7.500 6.200 8 6 8.700 6h6.600c.7 0 1.200.2 1.500.8l2 4.700 2.200 1V17Z"/><circle cx="7.500" cy="17" r="1.900"/><circle cx="16.500" cy="17" r="1.900"/><path d="M6 11.500h12"/>',
  CLIENT: '<circle cx="12" cy="8" r="4"/><path d="M4.500 21c.5-5 3.500-7.500 7.500-7.500s7 2.500 7.500 7.500"/>',
  VOYAGE: '<path d="M5 21V10.500a7 7 0 0 1 14 0V21M2 16c4 3 6-3 10-2s7 3 10-1"/>',
  BANQUE: '<path d="M3 6.500h18v12H3ZM3 10.500h18M6.500 15h4"/>',
  FACTURE: '<path d="M6 3h12v18l-3-2-3 2-3-2-3 2ZM9 8h6M9 12h6"/>',
  MAIL: '<path d="M3 6h18v12H3ZM3 7l9 7 9-7"/>',
  ARRIVEE: '<path d="M6 21V4M6 4.500c4-2 7 2 12 0v8.500c-5 2-8-2-12 0"/>',
};
export const icone = (nom) => `<svg class="icone" viewBox="0 0 24 24" aria-hidden="true">${ICONES[nom]}</svg>`;

/** La petite marque : une arche avec le fil du voyage qui la traverse. */
export function marque() {
  return `<svg class="marque" viewBox="0 0 48 48" aria-hidden="true"><path d="M9 45V24.500A16.500 16.500 0 1 1 39 24.500V45Z" fill="#1B5DB8"/><path d="M15 45V26a10.500 10.500 0 1 1 18 0v19Z" fill="#fff"/><path d="M2 35c8 5 12-6 21-4 4 1 3 7-.5 6.500S20 31 26 29.500 38 34 46 28" fill="none" stroke="#F2B92E" stroke-width="3.600" stroke-linecap="round"/></svg>`;
}

// ---------- Passeport et billets ----------

const ENCRES = { Istanbul: '#7A3E68', Rome: '#9A4A22', Paris: '#164C9C', Marrakech: '#B0432F', Barcelone: '#1D7A9A', 'Le Caire': '#8A5A00' };

/** Un tampon de passeport. Sans date, seulement son emplacement en pointillé. */
export function timbre(ville, date) {
  const id = unique('timbre'); const c = date ? ENCRES[ville] : '#8FA6C6';
  const texte = (d, y, taille) => `<text x="80" y="${y}" text-anchor="middle" font-size="${taille}" fill="${c}">${d}</text>`;
  return `<svg class="timbre" viewBox="0 0 160 160" aria-hidden="true"><defs><path id="${id}" d="M80 80m-56 0a56 56 0 1 1 112 0"/></defs>
    <circle cx="80" cy="80" r="74" fill="none" stroke="${c}" stroke-width="${date ? 4 : 2}" ${date ? '' : 'stroke-dasharray="5 7"'}/>
    ${date ? `<circle cx="80" cy="80" r="46" fill="none" stroke="${c}" stroke-width="2"/>` : ''}
    <text font-size="20" font-weight="700" fill="${c}"><textPath href="#${id}" startOffset="50%" text-anchor="middle">${ville}</textPath></text>
    ${date ? `<svg x="62" y="44" width="36" height="36" viewBox="0 0 24 24" fill="none" stroke="${c}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${ICONES.VOYAGE}</svg>${texte(date.split('-').reverse().slice(0, 2).join('.'), 98, 17)}${texte(date.slice(0, 4), 115, 14)}` : texte('à découvrir', 88, 15)}</svg>`;
}

const CODE39 = { 0: 'nnnwwnwnn', 1: 'wnnwnnnnw', 2: 'nnwwnnnnw', 3: 'wnwwnnnnn', 4: 'nnnwwnnnw', 5: 'wnnwwnnnn', 6: 'nnwwwnnnn', 7: 'nnnwnnwnw', 8: 'wnnwnnwnn', 9: 'nnwwnnwnn',
  A: 'wnnnnwnnw', B: 'nnwnnwnnw', C: 'wnwnnwnnn', D: 'nnnnwwnnw', E: 'wnnnwwnnn', F: 'nnwnwwnnn', H: 'wnnnnwwnn', R: 'wnnnnnwwn', '-': 'nwnnnnwnw', '*': 'nwnnwnwnn' };

/** Un vrai code-barres Code 39 : un lecteur y retrouve la référence du voyage. */
export function code39(texte) {
  let x = 0; let barres = '';
  for (const lettre of `*${texte}*`) {
    [...(CODE39[lettre] || CODE39['-'])].forEach((l, i) => { const e = l === 'w' ? 2.6 : 1; if (i % 2 === 0) barres += `<rect x="${x.toFixed(1)}" width="${e}" height="40"/>`; x += e; });
    x += 1;
  }
  return `<svg class="code" viewBox="-10 0 ${(x + 20).toFixed(1)} 40" preserveAspectRatio="none" role="img" aria-label="Code-barres ${texte}">${barres}</svg>`;
}
