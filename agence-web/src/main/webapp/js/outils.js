// Petites fonctions partagées par tous les écrans.

/** Échappe tout ce qui vient d'un service ou d'un formulaire avant de l'écrire dans la page. */
export const e = (texte) => String(texte ?? '').replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`);

const nombre = new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 3 });
export const dt = (montant) => `${nombre.format(montant)}\u00a0DT`;

export const versIso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
export const dansJours = (n) => { const d = new Date(); d.setDate(d.getDate() + n); return versIso(d); };
const lire = (iso) => new Date(`${iso}T00:00:00`);
export const nuits = (debut, fin) => Math.round((lire(fin) - lire(debut)) / 86400000);

export function periode(debut, fin) {
  const a = lire(debut); const b = lire(fin);
  const f = (d, o) => d.toLocaleDateString('fr-FR', o);
  if (a.getFullYear() !== b.getFullYear()) return `du ${f(a, { day: 'numeric', month: 'long', year: 'numeric' })} au ${f(b, { day: 'numeric', month: 'long', year: 'numeric' })}`;
  const debutTexte = a.getMonth() === b.getMonth() ? a.getDate() : f(a, { day: 'numeric', month: 'long' });
  return `du ${debutTexte} au ${f(b, { day: 'numeric', month: 'long', year: 'numeric' })}`;
}

export const pluriel = (n, mot) => `${n}\u00a0${mot}${n > 1 ? 's' : ''}`;
export const heure = (moment) => new Date(moment).toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit', second: '2-digit' });
export const attendre = (ms) => new Promise((r) => { setTimeout(r, ms); });
/** Fait défiler un montant jusqu'à sa valeur. Le texte final est toujours exact. */
export function compter(zone, valeur, ecrire, duree = 900) {
  if (calme() || !valeur) { zone.textContent = ecrire(valeur); return; }
  const debut = performance.now();
  const pas = (t) => {
    if (!zone.isConnected) return;
    const p = Math.min(1, Math.max(0, (t - debut) / duree));
    zone.textContent = ecrire(p === 1 ? valeur : Math.round(valeur * (1 - (1 - p) ** 3)));
    if (p < 1) requestAnimationFrame(pas);
  };
  requestAnimationFrame(pas);
}
export const calme = () => matchMedia('(prefers-reduced-motion: reduce)').matches;
export const annoncer = (texte) => { document.getElementById('annonce').textContent = texte; };
/** « à Rome », mais « au Caire ». */
export const aVille = (ville) => (ville.startsWith('Le ') ? `au ${ville.slice(3)}` : `à ${ville}`);
export const pourVille = (ville) => (ville.startsWith('Le ') ? `le ${ville.slice(3)}` : ville);
