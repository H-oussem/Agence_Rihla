// Connexion et inscription. Deux sessions possibles : la cliente du site, et l'agent de l'agence.
// Le jeton JWT reste dans sessionStorage : il disparaît quand on ferme l'onglet.

import { api, sessions, fermerSession, ouvrirSession } from './api.js';
import { e } from './outils.js';

const DEMO = {
  CLIENT: { email: 'amira@exemple.tn', motDePasse: 'amira2026', texte: 'Entrer comme Amira, cliente de démonstration' },
  AGENT: { email: 'agent@exemple.tn', motDePasse: 'agent2026', texte: 'Entrer comme agent de démonstration' },
};

/** Affiche le formulaire dans `zone` et appelle `apres` une fois la personne connectée. */
export function formulaireCompte(zone, role, apres) {
  let inscription = false;
  const dessiner = () => {
    zone.innerHTML = `<form class="compte" novalidate>
      ${inscription ? '<label>Nom complet<input name="nom" autocomplete="name" required></label>' : ''}
      <label>E-mail<input name="email" type="email" autocomplete="email" required></label>
      ${inscription ? '<label>Téléphone<input name="telephone" type="tel" autocomplete="tel"></label>' : ''}
      <label>Mot de passe<input name="motDePasse" type="password" autocomplete="${inscription ? 'new' : 'current'}-password" required minlength="8"></label>
      <p class="erreur" role="alert"></p>
      <button class="principal">${inscription ? 'Créer mon compte' : 'Se connecter'}</button>
      ${role === 'CLIENT' ? `<button type="button" class="lien" data-bascule>${inscription ? "J'ai déjà un compte" : 'Créer un compte'}</button>` : ''}
      <button type="button" class="lien" data-demo>${DEMO[role].texte}</button></form>`;
    zone.querySelector('[data-bascule]')?.addEventListener('click', () => { inscription = !inscription; dessiner(); zone.querySelector('input').focus(); });
    zone.querySelector('[data-demo]').addEventListener('click', () => entrer(DEMO[role]));
    zone.querySelector('form').addEventListener('submit', (ev) => { ev.preventDefault(); envoyer(ev.target); });
  };
  const erreur = (texte) => { zone.querySelector('.erreur').textContent = texte; };
  const entrer = async ({ email, motDePasse }) => {
    try {
      const s = await api.connecter({ email, motDePasse });
      if (s.client.role !== role) { erreur(role === 'AGENT' ? "Ce compte n'est pas celui d'un agent." : 'Ce compte est celui d\'un agent. Utilisez l\'espace agence.'); return; }
      ouvrirSession(role, s);
      afficherCompte();
      apres(s.client);
    } catch (refus) { erreur(refus.message); }
  };
  const envoyer = async (form) => {
    const d = Object.fromEntries(new FormData(form));
    const probleme = inscription && !d.nom.trim() ? 'Indiquez votre nom.'
      : !form.email.value || !form.email.validity.valid ? 'Indiquez un e-mail valide, comme nom@exemple.tn.'
        : d.motDePasse.length < 8 ? 'Le mot de passe a au moins 8 caractères.' : '';
    erreur(probleme);
    if (probleme) return;
    try {
      if (inscription) await api.inscrire(d);
      await entrer(d);
    } catch (refus) { erreur(refus.message); }
  };
  dessiner();
}

/** La zone de compte dans l'en-tête. */
export function afficherCompte() {
  const zone = document.getElementById('compte');
  const client = sessions.CLIENT?.client;
  zone.innerHTML = client
    ? `<a href="#/compte" class="prenom">${e(client.nom.split(' ')[0])}<span class="nouveaux"></span></a><button type="button" class="lien">Quitter</button>`
    : '<a href="#/mes-voyages">Se connecter</a>';
  zone.querySelector('button')?.addEventListener('click', () => {
    fermerSession('CLIENT'); afficherCompte(); location.hash = '#/';
  });
}
