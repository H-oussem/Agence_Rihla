// Le catalogue de l'agence : créer, modifier, fermer et supprimer les offres des trois partenaires.

import { api, sessions, TYPES, SERVICES } from './api.js';
import { definirContexte } from './coulisses.js';
import { entreeAgence, ongletsAgence } from './agence.js';
import { VILLES } from './dessins.js';
import { nomOffre } from './ecrans.js';
import { e, dt, pluriel, annoncer } from './outils.js';

const TITRES = { VOL: 'Vols', HOTEL: 'Hôtels', VOITURE: 'Voitures' };
const NOUVEAU = { VOL: 'Ajouter un vol', HOTEL: 'Ajouter un hôtel', VOITURE: 'Ajouter une voiture' };
const ville = ['ville', 'Ville', 'choix', Object.keys(VILLES)];
const CHAMPS = {
  VOL: [['compagnie', 'Compagnie', 'text'], ['numero', 'Numéro', 'text', 10], ville, ['heureDepart', 'Départ de Tunis', 'time'], ['heureArrivee', 'Arrivée', 'time'], ['heureRetour', 'Départ du retour', 'time'], ['escales', 'Escales', 'number', 0], ['prix', 'Prix par personne (DT)', 'number', 1], ['places', 'Places', 'number', 0]],
  HOTEL: [['nom', 'Nom', 'text'], ville, ['quartier', 'Quartier', 'text'], ['etoiles', 'Étoiles', 'choix', [1, 2, 3, 4, 5]], ['prixNuit', 'Prix par nuit (DT)', 'number', 1], ['chambres', 'Chambres', 'number', 0], ['atouts', 'Atouts', 'text']],
  VOITURE: [['modele', 'Modèle', 'text'], ['categorie', 'Catégorie', 'choix', ['Citadine', 'Compacte', 'SUV', 'Familiale']], ville, ['loueur', 'Loueur', 'text'], ['boite', 'Boîte', 'choix', ['manuelle', 'automatique']], ['sieges', 'Places', 'number', 1], ['prixJour', 'Prix par jour (DT)', 'number', 1], ['quantite', 'Voitures', 'number', 0]],
};
const RESUME = {
  VOL: (o) => [`${o.heureDepart}, ${o.escales ? pluriel(o.escales, 'escale') : 'direct'}`, dt(o.prix), pluriel(o.places, 'place')],
  HOTEL: (o) => [`${pluriel(o.etoiles, 'étoile')}, ${o.quartier || 'quartier non précisé'}`, dt(o.prixNuit), pluriel(o.chambres, 'chambre')],
  VOITURE: (o) => [`${o.categorie}, ${o.loueur}`, dt(o.prixJour), pluriel(o.quantite, 'voiture')],
};

function champ([cle, nom, genre, option], o) {
  const valeur = o ? o[cle] : genre === 'number' ? '' : genre === 'choix' ? option[0] : '';
  if (genre === 'choix') return `<label>${nom}<select name="${cle}">${option.map((x) => `<option ${String(x) === String(valeur) ? 'selected' : ''}>${x}</option>`).join('')}</select></label>`;
  return `<label>${nom}<input name="${cle}" type="${genre}" value="${e(valeur)}" ${genre === 'number' ? `min="${option}" step="${cle.startsWith('prix') ? 'any' : 1}"` : ''} ${genre === 'text' ? `maxlength="${option || 60}"` : ''} ${cle === 'atouts' ? '' : 'required'}></label>`;
}

export async function catalogue(main) {
  definirContexte(null);
  if (!sessions.AGENT) { entreeAgence(main, 'Le catalogue', () => catalogue(main)); return; }
  let type = 'HOTEL'; let offres = []; let filtre = ''; let recherche = '';
  main.innerHTML = `<div class="page">${ongletsAgence('catalogue')}<h1>Le catalogue</h1><p class="chapeau">Fermer une offre répare tout de suite les voyages qui l'utilisent.</p>
    <div class="outils"><div class="bascule" role="group" aria-label="Type d'offre">${TYPES.map((t) => `<button type="button" data-type="${t}" aria-pressed="${t === type}">${TITRES[t]}</button>`).join('')}</div>
      <label>Ville<select id="filtre"><option value="">Toutes</option>${Object.keys(VILLES).map((v) => `<option>${v}</option>`).join('')}</select></label>
      <label>Chercher<input type="search" id="recherche"></label><button type="button" class="principal" id="ajouter"></button></div>
    <p class="nouvelle" role="status"></p><p class="erreur" role="alert"></p><div id="offres-agence" class="defilant"></div>
    <dialog class="fiche" aria-labelledby="titre-fiche"></dialog></div>`;
  const $ = (s) => main.querySelector(s); const fiche = $('.fiche');
  const dire = (texte) => { $('.page > .erreur').textContent = ''; $('.nouvelle').textContent = texte; annoncer(texte); };
  const refuser = (refus) => {
    if (refus.statut === 401) { fiche.close(); catalogue(main); return; }
    $('.nouvelle').textContent = ''; $('.page > .erreur').textContent = refus.message;
  };

  const dessiner = () => {
    $('#ajouter').textContent = NOUVEAU[type];
    const vues = offres.filter((o) => (!filtre || o.ville === filtre) && nomOffre(type, o).toLowerCase().includes(recherche));
    $('#offres-agence').innerHTML = vues.length ? `<table class="offres-table"><thead><tr><th scope="col">Offre</th><th scope="col">Ville</th><th scope="col">Prix</th><th scope="col">Stock</th><th scope="col">État</th><th scope="col"><span class="invisible">Actions</span></th></tr></thead><tbody>${vues.map((o) => {
      const [detail, prix, stock] = RESUME[type](o); const nom = e(nomOffre(type, o));
      return `<tr data-id="${o.id}" class="${o.ouvert ? '' : 'fermee'}"><th scope="row">${nom}<small>${e(detail)}</small></th><td>${e(o.ville)}</td><td>${prix}</td><td>${stock}</td>
        <td><span class="vente">${o.ouvert ? 'En vente' : 'Fermée'}</span></td><td class="gestes-ligne"><button type="button" class="lien" data-action="modifier" aria-label="Modifier ${nom}">Modifier</button> <button type="button" class="lien" data-action="basculer" aria-label="${o.ouvert ? 'Fermer' : 'Rouvrir'} ${nom}">${o.ouvert ? 'Fermer' : 'Rouvrir'}</button> <button type="button" class="lien grave" data-action="supprimer" aria-label="Supprimer ${nom}">Supprimer</button></td></tr>`;
    }).join('')}</tbody></table>` : '<p class="vide">Aucune offre ne correspond.</p>';
  };
  const charger = async () => {
    const demande = type;
    try { const l = await api.toutesLesOffres(type); if (demande !== type || !fiche.isConnected) return; offres = l; dessiner(); } catch { if (demande === type && fiche.isConnected) { offres = []; $('#offres-agence').innerHTML = `<p class="erreur">${SERVICES[type].service} ne répond pas. Réessayez dans un instant.</p>`; } }
  };

  const ouvrirFiche = (o) => {
    const t = type;
    fiche.innerHTML = `<form novalidate><h2 id="titre-fiche">${o ? e(nomOffre(t, o)) : NOUVEAU[t]}</h2><div class="champs">${CHAMPS[t].map((c) => champ(c, o)).join('')}</div>
      <p class="erreur" role="alert"></p><p class="gestes"><button class="principal">${o ? 'Enregistrer' : 'Mettre en vente'}</button> <button type="button" class="lien" data-fermer>Annuler</button></p></form>`;
    fiche.querySelector('[data-fermer]').addEventListener('click', () => fiche.close());
    fiche.querySelector('form').addEventListener('submit', async (ev) => {
      ev.preventDefault();
      const f = ev.target; const invalide = [...f.elements].find((x) => x.willValidate && !x.checkValidity());
      if (invalide) { f.querySelector('.erreur').textContent = `${invalide.closest('label').firstChild.textContent} : vérifiez ce champ.`; invalide.focus(); return; }
      const corps = { ...(o || { ouvert: true, ...(t === 'VOL' ? { depart: 'Tunis' } : {}) }) };
      CHAMPS[t].forEach(([cle, , genre]) => { corps[cle] = genre === 'number' || cle === 'etoiles' ? Number(f.elements[cle].value) : f.elements[cle].value.trim(); });
      const bouton = f.querySelector('.principal'); bouton.disabled = true;
      try {
        const r = await (o ? api.modifierOffre(t, corps) : api.creerOffre(t, corps));
        fiche.close(); dire(o ? `${nomOffre(t, r)} est à jour.` : `${nomOffre(t, r)} est en vente.`); await charger();
      } catch (refus) {
        if (refus.statut === 401) { refuser(refus); return; }
        f.querySelector('.erreur').textContent = refus.message; bouton.disabled = false;
      }
    });
    fiche.showModal();
  };

  main.querySelector('.bascule').addEventListener('click', (ev) => {
    if (!ev.target.dataset.type) return;
    type = ev.target.dataset.type;
    main.querySelectorAll('.bascule button').forEach((b) => b.setAttribute('aria-pressed', b.dataset.type === type));
    $('.nouvelle').textContent = ''; $('.page > .erreur').textContent = ''; offres = []; dessiner(); charger();
  });
  $('#filtre').addEventListener('change', (ev) => { filtre = ev.target.value; dessiner(); });
  $('#recherche').addEventListener('input', (ev) => { recherche = ev.target.value.trim().toLowerCase(); dessiner(); });
  $('#ajouter').addEventListener('click', () => ouvrirFiche(null));
  $('#offres-agence').addEventListener('click', async (ev) => {
    const { action } = ev.target.dataset; if (!action) return;
    const o = offres.find((x) => x.id === Number(ev.target.closest('tr').dataset.id)); const nom = nomOffre(type, o);
    if (action === 'modifier') { ouvrirFiche(o); return; }
    if (action === 'supprimer' && ev.target.dataset.sur !== 'oui') { ev.target.dataset.sur = 'oui'; ev.target.textContent = 'Confirmer la suppression'; return; }
    ev.target.disabled = true;
    try {
      if (action === 'supprimer') { await api.supprimerOffre(type, o.id); dire(`${nom} est supprimé du catalogue.`); }
      else { await api.modifierOffre(type, { ...o, ouvert: !o.ouvert }); dire(o.ouvert ? `${nom} est fermé. Les voyages concernés sont en cours de réparation.` : `${nom} est de nouveau en vente.`); }
    } catch (refus) { refuser(refus); if (refus.statut === 401) return; }
    await charger();
  });
  charger();
}
