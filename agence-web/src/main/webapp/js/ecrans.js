// Un écran = une fonction qui remplit <main>. Elle peut renvoyer une fonction de nettoyage.

import { api, sessions, TYPES } from './api.js';
import { formulaireCompte, afficherCompte } from './compte.js';
import { VILLES, vue, porte, bougainvillier, facade, voiture, avion, icone, marque, timbre, petalesQuiTombent } from './dessins.js';
import { creerFil, etatDuFil } from './fil.js';
import { ongletsClient, compterMessages } from './espace.js';
import { installerPortes } from './passage.js';
import { adresse, compositions, enregistrerDates } from './destinations.js';
import { creerTableau } from './tableau.js';
import { proposerChoix } from './choix.js';
import { definirContexte } from './coulisses.js';
import { e, dt, dansJours, versIso, nuits, periode, pluriel, heure, annoncer, attendre, calme, aVille, pourVille } from './outils.js';

const CLE = 'rihla';
const initial = { ville: null, debut: dansJours(21), fin: dansJours(25), voyageurs: 2, choix: {}, supplement: 200 };
export const etat = { ...initial, ...JSON.parse(sessionStorage.getItem(CLE) || '{}') };
export const garder = () => sessionStorage.setItem(CLE, JSON.stringify(etat));
/** « Les voyages de Nour », mais « Les voyages d'Amira ». */
const titreListe = (prenom) => `Les voyages ${/^[aeiouyàâéèêëîïôûù]/i.test(prenom) ? "d'" : 'de '}${e(prenom)}`;
const aller = (chemin) => { location.hash = chemin; };
export const resume = (v) => `${periode(v.debut, v.fin)}, ${pluriel(v.voyageurs, 'voyageur')}`;

// ---------- Accueil ----------

const EXEMPLE = {
  destination: 'Rome',
  prestations: [
    { type: 'VOL', nom: 'ITA Airways AZ 330', detail: 'départ 08:10, direct', montant: 1040 },
    { type: 'HOTEL', nom: 'Radisson Blu GHR', detail: '4 étoiles, Parioli', montant: 1260 },
    { type: 'HOTEL', nom: 'Mercure Colosseo', detail: '4 étoiles, Colisée', montant: 1352 },
    { type: 'VOITURE', nom: 'Toyota Corolla hybride', detail: 'boîte automatique, 5 places', montant: 720 },
  ],
  etapes: [
    { service: 'vol-service', type: 'VOL', resultat: 'OK', message: '' },
    { service: 'hotel-service', type: 'HOTEL', resultat: 'ECHEC', message: '' },
    { service: 'hotel-service', type: 'HOTEL', resultat: 'REMPLACEMENT', message: '' },
    { service: 'voiture-service', type: 'VOITURE', resultat: 'OK', message: '' },
  ],
};

export function accueil(main) {
  definirContexte(null);
  main.innerHTML = `
    <section class="mur">
      ${bougainvillier()}${petalesQuiTombent()}
      <div class="accroche">
        <h1>Six portes, six voyages</h1>
        <p>Vol, hôtel et voiture se réservent ensemble. Si l'un des trois manque, nous le remplaçons et vous gardez le reste.</p>
      </div>
      <form class="ticket" novalidate>
        <label>Départ de Tunis<input type="date" name="debut" min="${dansJours(1)}" value="${etat.debut}" required></label>
        <label>Retour<input type="date" name="fin" value="${etat.fin}" required></label>
        <label>Voyageurs<select name="voyageurs">${[1, 2, 3, 4, 5, 6, 7].map((n) => `<option ${n === etat.voyageurs ? 'selected' : ''}>${n}</option>`).join('')}</select></label>
        <p class="duree"></p>
        <div class="talon"><button class="principal">Chercher par budget</button></div>
        <p class="erreur" role="alert"></p>
      </form>
      <div class="portes" role="group" aria-label="Six destinations">
        ${Object.keys(VILLES).map((v, i) => `<a class="porte" href="#/destinations/${encodeURIComponent(v)}" data-ville="${v}" style="--i:${i}">
          ${porte(v, i)}<span class="plaque"><strong>${v}</strong><span>${VILLES[v]}</span><b class="prix-porte">Calcul en cours</b></span></a>`).join('')}
      </div>
    </section>
    <section class="tableau" aria-label="Prochains départs"></section>
    <section class="promesse">
      <div class="promesse-texte">
        <h2>Et si l'hôtel est complet au moment de payer ?</h2>
        <p>Ailleurs, tout le voyage est annulé. Ici, nous cherchons un hôtel du même niveau, aux mêmes dates et dans la limite que vous avez fixée. Le vol et la voiture ne bougent pas.</p>
        <button type="button" class="secondaire" id="rejouer">Revoir l'exemple</button>
      </div>
      <div id="exemple"></div>
    </section>`;

  const portes = main.querySelector('.portes'); const form = main.querySelector('form');
  installerPortes(portes);

  const tableau = creerTableau(main.querySelector('.tableau'), adresse);
  const villes = Object.keys(VILLES); let demande = 0;
  // Chaque service est interrogé à part : sans hotel-service, les portes perdent leur prix mais le tableau garde ses vols
  const chargerPrix = async () => {
    const moi = ++demande; const criteres = { ...etat };
    form.querySelector('.duree').innerHTML = `<strong>${pluriel(nuits(etat.debut, etat.fin), 'nuit')}</strong> sur place`;
    const recu = await Promise.all(villes.map((ville) => Promise.allSettled(TYPES.map((type) => api.offres(type, { ...criteres, ville })))));
    if (moi !== demande || !form.isConnected) return;
    villes.forEach((ville, i) => {
      const complet = recu[i].every((x) => x.status === 'fulfilled');
      const liste = complet && compositions(Object.fromEntries(TYPES.map((type, k) => [type, recu[i][k].value])));
      const zone = portes.querySelector(`[data-ville="${ville}"] .prix-porte`);
      zone.textContent = !complet ? 'Prix indisponible' : liste.length ? `dès ${dt(liste[0].prix)}` : 'Complet à ces dates';
      zone.classList.toggle('connu', Boolean(complet && liste.length));
    });
    const vols = recu.map((x) => x[TYPES.indexOf('VOL')]).filter((x) => x.status === 'fulfilled');
    tableau.remplir(vols.length ? vols.flatMap((x) => x.value) : null, criteres.debut, criteres.voyageurs);
  };
  form.addEventListener('change', (ev) => { if (enregistrerDates(form, ev.target)) chargerPrix(); });
  form.addEventListener('submit', (ev) => { ev.preventDefault(); if (enregistrerDates(form, form.fin)) aller('#/destinations'); });
  chargerPrix();

  const fil = creerFil(main.querySelector('#exemple'));
  fil.montrer(etatDuFil(EXEMPLE, 0));
  const jouer = () => fil.jouer(EXEMPLE, 0);
  main.querySelector('#rejouer').addEventListener('click', jouer);
  const vigie = new IntersectionObserver((vus) => { if (vus.some((x) => x.isIntersecting)) { vigie.disconnect(); jouer(); } }, { threshold: 0.6 });
  vigie.observe(main.querySelector('#exemple'));
  return () => { fil.detruire(); vigie.disconnect(); tableau.detruire(); };
}

// ---------- Composer le voyage ----------

const reste = (n, mot) => (n <= 5 ? `<small class="rare">Plus que ${pluriel(n, mot)}</small>` : '');

export const LIVREES = { Tunisair: '#C4262E', Nouvelair: '#1D7A9A', 'Turkish Airlines': '#8A1F3A', 'ITA Airways': '#1F5FA8', 'Air France': '#12306B', 'Royal Air Maroc': '#A3472B', Vueling: '#B57A00', EgyptAir: '#2B4A7E' };

const LIGNES = {
  VOL: (o) => ({
    image: `<span class="vignette billet" style="--livree:${LIVREES[o.compagnie] || 'var(--porte)'}">${avion()}</span>`,
    texte: `<strong>${e(o.compagnie)} ${e(o.numero)}</strong>
      <span class="trajet"><b>${e(o.heureDepart)}</b><i><em>${o.escales ? pluriel(o.escales, 'escale') : 'direct'}</em></i><b>${e(o.heureArrivee)}</b></span>
      <small>Retour à ${e(o.heureRetour)}</small>${reste(o.disponibles, 'place')}`,
    unite: `${dt(o.prix)} par personne`,
  }),
  HOTEL: (o) => ({
    image: facade(o),
    texte: `<strong>${e(o.nom)}</strong><span>${pluriel(o.etoiles, 'étoile')}, quartier ${e(o.quartier)}</span><small>${e(o.atouts)}</small>${reste(o.disponibles, 'chambre')}`,
    unite: `${dt(o.prixNuit)} par nuit et par chambre`,
  }),
  VOITURE: (o) => ({
    image: voiture(o),
    texte: `<strong>${e(o.modele)}</strong><span>${o.sieges} places, boîte ${e(o.boite)}</span><small>${e(o.loueur)}</small>${reste(o.disponibles, 'voiture')}`,
    unite: `${dt(o.prixJour)} par jour`,
  }),
};
/** Ce qui rend une offre plus confortable : moins d'escales, plus d'étoiles, une voiture plus grande. */
const CONFORT = { VOL: (o) => -o.escales, HOTEL: (o) => o.etoiles, VOITURE: (o) => ({ Citadine: 0, Compacte: 1, Familiale: 2, SUV: 3 })[o.categorie] || 0 };
/** Un filtre par type d'offre. L'offre déjà choisie reste visible, même si le filtre l'écarte. */
const FILTRES = {
  VOL: { nom: 'Vols', choix: [['', 'tous'], ['direct', 'directs']], garde: (o) => o.escales === 0 },
  HOTEL: { nom: 'Hôtels', choix: [['', 'tous'], ['3', '3 étoiles et plus'], ['4', '4 étoiles et plus'], ['5', '5 étoiles']], garde: (o, f) => o.etoiles >= Number(f) },
  VOITURE: { nom: 'Voitures', choix: [['', 'toutes'], ...['Citadine', 'Compacte', 'SUV', 'Familiale'].map((c) => [c, c.toLowerCase().replace('suv', 'SUV')])], garde: (o, f) => o.categorie === f },
};
const TITRES = { VOL: 'Votre vol', HOTEL: 'Votre hôtel', VOITURE: 'Votre voiture' };
export const nomOffre = (type, o) => (type === 'VOL' ? `${o.compagnie} ${o.numero}` : type === 'HOTEL' ? o.nom : o.modele);

function recapitulatif(choisies, plus = '', arrivee = null) {
  const total = choisies.reduce((s, c) => s + c.offre.montant, 0);
  return `<div class="recap-tete">${vue(etat.ville)}<div><h2>${e(etat.ville)}</h2><p>${resume(etat)}</p></div></div>
    <ol class="petit-fil">${TYPES.map((type) => { const c = choisies.find((x) => x.type === type); return `<li class="${c ? 'pris' : ''} ${type === arrivee ? 'arrive-ici' : ''}"><span class="point">${icone(type)}</span><span>${c ? `<strong>${e(nomOffre(type, c.offre))}</strong><b>${dt(c.offre.montant)}</b>` : `<em>${TITRES[type]} reste à choisir</em>`}</span></li>`; }).join('')}</ol>
    <p class="total"><span>Total</span><strong>${dt(total)}</strong></p>${plus}`;
}

export async function composer(main) {
  if (!etat.ville) { aller('#/'); return undefined; }
  main.innerHTML = `<div class="page deux"><div><h1>Composez votre voyage ${e(aVille(etat.ville))}</h1>
    <p class="chapeau">${resume(etat)}. <a href="#/">Modifier</a></p>
    <p class="tri"><label>Trier par <select id="tri"><option value="prix">prix</option><option value="confort" ${etat.tri === 'confort' ? 'selected' : ''}>confort</option></select></label>${TYPES.map((t) => ` <label>${FILTRES[t].nom} <select data-filtre="${t}">${FILTRES[t].choix.map(([v, nom]) => `<option value="${v}" ${(etat.filtres?.[t] || '') === v ? 'selected' : ''}>${nom}</option>`).join('')}</select></label>`).join('')} <a href="#/destinations/${encodeURIComponent(etat.ville)}">Découvrir ${e(pourVille(etat.ville))}</a></p><div id="offres" aria-busy="true"><p class="attente">Recherche des offres libres.</p></div></div>
    <aside class="recap" id="recap"></aside></div>`;
  const zone = main.querySelector('#offres'); const recap = main.querySelector('#recap');
  let offres = {};

  const choisies = () => TYPES.filter((t) => etat.choix[t]).map((type) => ({ type, offre: offres[type]?.find((o) => o.id === etat.choix[type]) })).filter((c) => c.offre);

  const dessinerRecap = (arrivee) => {
    const liste = choisies();
    recap.innerHTML = recapitulatif(liste, `
      <div class="filet"><label for="supplement">Si une offre part avant votre paiement, remplacez-la jusqu'à <output id="valeur">${dt(etat.supplement)}</output> de plus.</label>
      <input type="range" id="supplement" min="0" max="800" step="50" value="${etat.supplement}"></div>
      <button type="button" class="principal" id="payer" ${liste.length < 3 ? 'disabled' : ''}>Continuer</button>`, arrivee);
    recap.querySelector('#supplement').addEventListener('input', (ev) => { etat.supplement = Number(ev.target.value); recap.querySelector('#valeur').textContent = dt(etat.supplement); garder(); });
    recap.querySelector('#payer').addEventListener('click', () => aller('#/payer'));
    definirContexte({ avantPaiement: true, debut: etat.debut, fin: etat.fin, voyageurs: etat.voyageurs,
      offres: Object.fromEntries(liste.map((c) => [c.type, { id: c.offre.id, nom: nomOffre(c.type, c.offre) }])) });
  };

  let resultats = [];
  const charger = async () => {
    resultats = await Promise.allSettled(TYPES.map((t) => api.offres(t, etat)));
    if (zone.isConnected) dessinerOffres();
  };
  const dessinerOffres = () => {
    zone.removeAttribute('aria-busy');
    offres = {};
    zone.innerHTML = TYPES.map((type, i) => {
      const r = resultats[i];
      if (r.status === 'rejected') return `<section class="choix"><h2>${TITRES[type]}</h2><p class="vide">${e(r.reason.statut >= 400 && r.reason.statut < 500 && r.reason.code ? r.reason.message : 'Ce service ne répond pas. Les autres offres restent visibles.')} <button type="button" class="lien" data-recharger>Réessayer</button></p></section>`;
      offres[type] = [...r.value].sort(etat.tri === 'confort' ? (a, b) => CONFORT[type](b) - CONFORT[type](a) || a.montant - b.montant : (a, b) => a.montant - b.montant);
      if (!offres[type].length) return `<section class="choix"><h2>${TITRES[type]}</h2><p class="vide">Rien de libre à ces dates. <a href="#/">Changez les dates</a> pour voir d'autres offres.</p></section>`;
      const filtre = etat.filtres?.[type];
      const vues = offres[type].filter((o) => !filtre || o.id === etat.choix[type] || FILTRES[type].garde(o, filtre));
      if (!vues.length) return `<section class="choix"><h2>${TITRES[type]}</h2><p class="vide">Aucune offre avec ce filtre. <button type="button" class="lien" data-sans-filtre="${type}">Tout afficher</button></p></section>`;
      return `<fieldset class="choix"><legend>${TITRES[type]}</legend>${vues.map((o) => {
        const l = LIGNES[type](o);
        return `<label class="offre"><input type="radio" name="${type}" value="${o.id}" ${etat.choix[type] === o.id ? 'checked' : ''}>${l.image}<span class="description">${l.texte}</span><span class="prix"><strong>${dt(o.montant)}</strong><small>${l.unite}</small></span></label>`;
      }).join('')}</fieldset>`;
    }).join('');
    dessinerRecap();
  };
  main.querySelector('#tri').addEventListener('change', (ev) => { etat.tri = ev.target.value; garder(); dessinerOffres(); });
  const filtrer = (type, valeur) => { etat.filtres = { ...etat.filtres, [type]: valeur }; garder(); dessinerOffres(); };
  main.querySelectorAll('[data-filtre]').forEach((s) => s.addEventListener('change', () => filtrer(s.dataset.filtre, s.value)));
  zone.addEventListener('change', (ev) => { etat.choix[ev.target.name] = Number(ev.target.value); garder(); dessinerRecap(ev.target.name); });
  zone.addEventListener('click', (ev) => { if (ev.target.matches('[data-recharger]')) charger(); const t = ev.target.dataset.sansFiltre; if (t) { main.querySelector(`[data-filtre=${t}]`).value = ''; filtrer(t, ''); } });
  await charger();
  return undefined;
}

export function demanderCompte(main, titrePage, texte, apres) {
  definirContexte(null);
  main.innerHTML = `<div class="page connexion"><div>${vue(etat.ville || 'Marrakech')}</div><section><h1>${titrePage}</h1><p class="chapeau">${texte}</p><div id="formulaire"></div></section></div>`;
  formulaireCompte(main.querySelector('#formulaire'), 'CLIENT', apres);
}

// ---------- Payer ----------

const CARTES = [
  ['4000000000000001', 'Carte approvisionnée', 'Le paiement passe.'],
  ['4000000000000002', 'Solde trop faible', 'La banque refuse, tout est libéré.'],
  ['4000000000000500', 'Panne de la banque', 'La banque renvoie une erreur technique.'],
];

export async function payer(main) {
  if (!etat.ville || TYPES.some((t) => !etat.choix[t])) { aller('#/composer'); return undefined; }
  if (!sessions.CLIENT) { demanderCompte(main, 'Connectez-vous pour réserver', 'Vos choix sont gardés.', () => payer(main)); return undefined; }
  main.innerHTML = '<div class="page"><p class="attente">Vérification du prix.</p></div>';
  let choisies;
  try {
    choisies = await Promise.all(TYPES.map(async (type) => ({ type, offre: await api.estimation(type, etat.choix[type], etat) })));
  } catch (refus) {
    main.innerHTML = `<div class="page"><h1>Le prix n'a pas pu être vérifié</h1><p>${e(refus.message)}</p><p><a class="secondaire" href="#/composer">Revenir aux offres</a></p></div>`;
    return undefined;
  }
  if (!main.querySelector('.attente')) return undefined;
  const total = choisies.reduce((s, c) => s + c.offre.montant, 0);
  definirContexte({ avantPaiement: true, debut: etat.debut, fin: etat.fin, voyageurs: etat.voyageurs,
    offres: Object.fromEntries(choisies.map((c) => [c.type, { id: c.offre.id, nom: nomOffre(c.type, c.offre) }])) });

  main.innerHTML = `<div class="page deux"><form class="paiement" novalidate>
      <h1>Il ne reste qu'à payer</h1>
      <p class="chapeau">Voyage au nom de ${e(sessions.CLIENT.client.nom)}. La confirmation ira à ${e(sessions.CLIENT.client.email)}.</p>
      <fieldset><legend>Votre carte</legend>
        <p>La banque est simulée. Ces trois numéros montrent ses trois réponses.</p>
        <div class="cartes">${CARTES.map(([n, nom, effet], i) => `<label class="carte"><input type="radio" name="carte" value="${n}" ${i === 0 ? 'checked' : ''}><strong>${nom}</strong><span>${n.replace(/(\d{4})(?=\d)/g, '$1 ')}</span><small>${effet}</small></label>`).join('')}</div>
      </fieldset>
      <p class="erreur" role="alert"></p>
      <button class="principal grand">Réserver et payer ${dt(total)}</button>
      <p class="precision">${etat.supplement ? `Au plus ${dt(total + etat.supplement)}, et seulement si une offre doit être remplacée.` : 'Vous ne paierez jamais plus : une offre perdue sera remplacée au même prix ou moins cher.'}</p>
    </form><aside class="recap">${recapitulatif(choisies)}<p><a href="#/composer">Changer une offre</a></p></aside></div>`;

  const form = main.querySelector('form');
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const erreur = form.querySelector('.erreur'); const bouton = form.querySelector('.principal');
    erreur.textContent = '';
    bouton.disabled = true; bouton.textContent = 'Réservation en cours';
    try {
      const v = await api.reserver({ debut: etat.debut, fin: etat.fin, voyageurs: etat.voyageurs,
        volId: etat.choix.VOL, hotelId: etat.choix.HOTEL, voitureId: etat.choix.VOITURE, supplementMax: etat.supplement, numeroCarte: form.carte.value });
      sessionStorage.setItem('rejouer', v.id);
      aller(`#/voyages/${v.id}`);
    } catch (refus) {
      const id = refus.ressource?.split('/').pop();
      if (id) { sessionStorage.setItem('rejouer', id); aller(`#/voyages/${id}`); return; }
      if (refus.statut === 401) { afficherCompte(); payer(main); return; }
      erreur.textContent = refus.message;
      bouton.disabled = false; bouton.textContent = `Réserver et payer ${dt(total)}`;
    }
  });
  return undefined;
}

// ---------- Suivre un voyage ----------

const PERDUS = { VOL: 'un autre vol', HOTEL: 'un autre hôtel', VOITURE: 'une autre voiture' };

function titre(v) {
  const lieu = aVille(v.destination);
  const changes = [...new Set(v.prestations.filter((p) => p.active && p.remplace).map((p) => PERDUS[p.type]))];
  if (v.statut === 'CONFIRMEE') return changes.length ? `Votre voyage ${lieu} est prêt, avec ${changes.join(' et ')}` : `Votre voyage ${lieu} est prêt`;
  if (v.statut === 'A_TRAITER') return `Un conseiller reprend votre voyage ${lieu}`;
  if (v.statut === 'ANNULEE') return v.montantPaye ? `Votre voyage ${lieu} est annulé et remboursé` : `Votre voyage ${lieu} n'a pas été réservé`;
  return `Votre voyage ${lieu} se prépare`;
}

function comptes(v) {
  const echec = [...v.etapes].reverse().find((x) => x.resultat === 'ECHEC');
  if (v.montantPaye == null && v.statut === 'A_TRAITER') return '<p class="erreur">Nous vérifions votre paiement avec la banque.</p><p>Si votre carte a été débitée, un agent vous rembourse.</p>';
  if (v.montantPaye == null) return `${echec ? `<p class="erreur">${e(echec.message)}</p>` : ''}<p>${v.etapes.some((x) => x.message === 'Paiement remboursé.') ? 'Votre paiement a été remboursé' : "Rien n'a été débité"} et les réservations déjà faites ont été rendues.</p><a class="principal" href="#/composer">Choisir d'autres offres</a>`;
  const ecart = v.montantPaye - v.montantPrevu;
  return `<dl><div><dt>Prix annoncé</dt><dd>${dt(v.montantPrevu)}</dd></div>
    ${ecart ? `<div><dt>${ecart > 0 ? 'Supplément du remplacement' : 'Remplacement moins cher'}</dt><dd>${ecart > 0 ? '+' : '−'}\u00a0${dt(Math.abs(ecart))}</dd></div>` : ''}
    <div class="fort"><dt>${v.statut === 'ANNULEE' ? 'Remboursé' : 'Vous avez payé'}</dt><dd>${dt(v.montantPaye)}</dd></div>
    ${v.priseEnCharge ? `<div class="offert"><dt>Payé par l'agence pour réparer</dt><dd>${dt(v.priseEnCharge)}</dd></div>` : ''}</dl>
    ${v.statut === 'CONFIRMEE' ? `<p class="vers-carnet"><a class="principal" href="#/voyages/${v.id}/carnet">Ouvrir le carnet de voyage</a></p>` : ''}
    ${v.numeroFacture ? `<p class="lien-facture"><a href="#/voyages/${v.id}/facture">Voir la facture ${e(v.numeroFacture)}</a></p>` : v.statut === 'CONFIRMEE' ? '<p class="lien-facture">Votre facture arrive un peu plus tard.</p>' : ''}
    ${v.statut === 'CONFIRMEE' || v.statut === 'A_TRAITER' ? '<button type="button" class="secondaire" id="annuler">Annuler ce voyage</button>' : ''}`;
}

const SIGNES = { OK: 'fait', ECHEC: 'échec', REMPLACEMENT: 'remplacé', COMPENSATION: 'défait' };

export async function suivre(main, id) {
  if (!sessions.CLIENT) { demanderCompte(main, 'Connectez-vous pour voir ce voyage', 'Chaque voyage n\'est visible que par son client.', () => { location.reload(); }); return undefined; }
  main.innerHTML = '<div class="page"><p class="attente">Ouverture du voyage.</p></div>';
  let v;
  try { v = await api.voyage(id); } catch (refus) {
    main.innerHTML = `<div class="page"><h1>${refus.statut === 403 ? 'Ce voyage est celui d\'un autre client' : 'Voyage introuvable'}</h1><p>${e(refus.message)}</p><p><a class="secondaire" href="#/mes-voyages">Voir mes voyages</a></p></div>`;
    return undefined;
  }
  main.innerHTML = `<div class="page suivi"><div class="tampon-pret" hidden></div><h1></h1><p class="chapeau"></p><div id="fil"></div><section id="choix" aria-live="polite"></section>
    <div class="deux bas"><section><div class="titre-ligne"><h2>Ce qui s'est passé</h2><button type="button" class="lien" id="revoir">Revoir</button><small>Le plus récent en premier</small></div><ol class="journal"></ol></section>
    <section class="comptes"><h2>Votre compte</h2><div id="comptes"></div></section></div></div>`;
  const $ = (s) => main.querySelector(s);
  const fil = creerFil($('#fil'));
  let occupe = false;
  let retirerChoix = () => {};

  const journal = (n) => {
    $('.journal').innerHTML = v.etapes.slice(0, n).reverse().map((x) => `<li class="${x.resultat.toLowerCase()}"><span class="signe">${SIGNES[x.resultat]}</span><p>${e(x.message)}</p><small>${e(x.service)}, ${heure(x.moment)}</small></li>`).join('');
  };
  const tampon = (frappe) => {
    const t = $('.tampon-pret');
    t.hidden = v.statut !== 'CONFIRMEE'; t.classList.toggle('frappe', frappe);
    t.innerHTML = t.hidden ? '' : timbre(v.destination, v.debut);
  };
  const finir = (frappe = false) => {
    tampon(frappe);
    $('h1').textContent = titre(v);
    $('.chapeau').textContent = `Référence ${v.reference}, ${resume(v)}`;
    $('#comptes').innerHTML = comptes(v);
    journal(v.etapes.length);
    const actifs = v.prestations.filter((p) => p.active);
    definirContexte(v.statut === 'CONFIRMEE' ? { avantPaiement: false, offres: Object.fromEntries(actifs.map((p) => [p.type, { id: p.offreId, nom: p.nom }])), apres: () => verifier() } : null);
    const aChoisir = v.statut === 'CONFIRMEE' && actifs.find((p) => p.choixOuvert);
    retirerChoix();
    retirerChoix = aChoisir ? proposerChoix($('#choix'), v, aChoisir, LIGNES[aChoisir.type], () => verifier()) : () => {};
    document.title = `${titre(v)} | Rihla`;
    annoncer(titre(v));
  };
  const jouer = async (depuis, enCours) => {
    occupe = true;
    retirerChoix(); retirerChoix = () => {};
    $('h1').textContent = enCours;
    $('.chapeau').textContent = `Référence ${v.reference}, ${resume(v)}`;
    $('.tampon-pret').hidden = true;
    $('#revoir').textContent = 'Passer';
    $('#comptes').innerHTML = '<p>Le montant final s\'affiche dès que tout est réglé.</p>';
    journal(depuis);
    const jusquAuBout = await fil.jouer(v, depuis, journal);
    if (!$('#revoir')) return;
    if (jusquAuBout && !calme()) await attendre(500);
    occupe = false; $('#revoir').textContent = 'Revoir';
    fil.montrer(etatDuFil(v)); finir(jusquAuBout);
  };
  const verifier = async () => {
    if (occupe) return;
    try {
      const recent = await api.voyage(id, true);
      if (occupe || !$('#revoir') || recent.etapes.length === v.etapes.length) return;
      const depuis = v.etapes.length;
      // La réparation est encore en cours : on attend qu'elle soit complète avant de la montrer
      await attendre(700);
      v = await api.voyage(id);
      await jouer(depuis, v.statut === 'ANNULEE' ? 'Annulation en cours' : v.etapes[depuis].resultat === 'ECHEC' ? 'Une réservation vient de tomber' : 'Nous nouons votre choix');
    } catch { /* service momentanément absent : on réessaie au prochain tour */ }
  };

  if (sessionStorage.getItem('rejouer') === String(id)) {
    sessionStorage.removeItem('rejouer');
    jouer(0, `Nous préparons votre voyage ${aVille(v.destination)}`);
  } else { fil.montrer(etatDuFil(v)); finir(); }

  $('#revoir').addEventListener('click', () => {
    if (occupe) { fil.arreter(); return; }
    jouer(0, `Nous préparons votre voyage ${aVille(v.destination)}`);
  });
  $('#comptes').addEventListener('click', async (ev) => {
    if (ev.target.id === 'annuler') {
      ev.target.outerHTML = '<div class="confirmer"><p>Tout sera libéré et remboursé. Annuler le voyage ?</p><button type="button" class="danger" id="oui">Oui, annuler</button> <button type="button" class="lien" id="non">Garder le voyage</button></div>';
      $('#non').focus();
    } else if (ev.target.id === 'non') { $('#comptes').innerHTML = comptes(v); $('#annuler').focus(); }
    else if (ev.target.id === 'oui') {
      ev.target.disabled = true;
      try { await api.annuler(id); await verifier(); } catch (refus) { $('#comptes').innerHTML = `<p class="erreur" role="alert">${e(refus.message)}</p>${comptes(v)}`; }
    }
  });
  const minuterie = setInterval(verifier, 2500);
  return () => { clearInterval(minuterie); retirerChoix(); fil.detruire(); document.title = 'Rihla, agence de voyages'; };
}

// ---------- Mes voyages ----------

const ETATS = { CONFIRMEE: 'Prêt', ANNULEE: 'Annulé', A_TRAITER: 'Suivi par un conseiller', EN_ATTENTE: 'En préparation' };

export async function mesVoyages(main) {
  definirContexte(null);
  if (!sessions.CLIENT) { demanderCompte(main, 'Retrouvez vos voyages', 'Connectez-vous, ou créez votre compte.', () => mesVoyages(main)); return; }
  main.innerHTML = `<div class="page">${ongletsClient('voyages')}<h1>${titreListe(sessions.CLIENT.client.nom.split(' ')[0])}</h1><div id="liste" aria-live="polite"><p class="attente">Recherche de vos voyages.</p></div></div>`;
  compterMessages();
  const liste = main.querySelector('#liste');
  try {
    const voyages = await api.voyages();
    liste.innerHTML = voyages.length ? `<ul class="voyages">${voyages.map((v) => {
      const changes = v.prestations.filter((p) => p.statut === 'REMPLACEE').length;
      return `<li><a href="#/voyages/${v.id}">${vue(v.destination)}<span><strong>${e(v.destination)}</strong><span>${resume(v)}</span><small>${v.reference}${changes ? `, ${pluriel(changes, 'remplacement')}` : ''}</small></span><b class="${v.statut.toLowerCase()}">${ETATS[v.statut]}</b></a></li>`;
    }).join('')}</ul>` : '<p class="vide">Aucun voyage pour le moment. <a href="#/">Choisissez une destination</a> pour commencer.</p>';
  } catch (refus) {
    if (refus.statut === 401) { afficherCompte(); mesVoyages(main); return; }
    liste.innerHTML = `<p class="erreur">${e(refus.message)}</p>`;
  }
}

// ---------- Facture ----------

const jour = (iso) => new Date(`${iso}T00:00:00`).toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' });

export async function facture(main, id) {
  definirContexte(null);
  if (!sessions.CLIENT) { demanderCompte(main, 'Connectez-vous pour voir la facture', '', () => { location.reload(); }); return; }
  try {
    const f = await api.facture(id);
    main.innerHTML = `<div class="page"><article class="facture ${f.statut === 'ANNULEE' ? 'annulee' : ''}">
      <header><div class="logo">${marque()}<span class="nom">Rihla</span></div><div><h1>Facture ${e(f.numero)}</h1><p>${jour(f.date)}</p></div></header>
      ${f.statut === 'ANNULEE' ? '<p class="tampon">Annulée</p>' : ''}
      <dl><div><dt>Client</dt><dd>${e(f.client)}</dd></div><div><dt>Objet</dt><dd>${e(f.objet)}</dd></div><div><dt>Référence</dt><dd>${e(f.reference)}</dd></div></dl>
      <table><thead><tr><th scope="col">Prestation</th><th scope="col">Montant</th></tr></thead>
        <tbody>${f.lignes.map((l) => `<tr><td>${e(l.libelle)}</td><td>${dt(l.montant)}</td></tr>`).join('')}</tbody>
        <tfoot><tr><th scope="row">Total payé</th><td>${dt(f.total)}</td></tr></tfoot></table>
      <p class="mention">Document de démonstration, émis par le service SOAP de facturation.</p></article>
      <p class="actions"><button type="button" class="principal" id="imprimer">Imprimer</button> <a class="secondaire" href="#/voyages/${id}">Revenir au voyage</a></p></div>`;
    main.querySelector('#imprimer').addEventListener('click', () => print());
  } catch (refus) {
    main.innerHTML = `<div class="page"><h1>Facture indisponible</h1><p>${e(refus.message)}</p><p><a class="secondaire" href="#/voyages/${id}">Revenir au voyage</a></p></div>`;
  }
}
