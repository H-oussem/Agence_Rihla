# Rihla, agence de voyages en ligne

**Un vol, un hôtel et une voiture réservés ensemble. Si l'un des trois manque, Rihla le remplace et garde les deux autres.**

Projet SOA de **Houssem Sassi** et **Nour El Houda Jaziri**, TD1-TP1, 3ème année LI, ESST Hammam Sousse, 2026-2027.

![Le curseur ouvre la porte de Rome, un clic la fait franchir et la page de la ville apparaît](docs/images/porte.gif)

Sur la plupart des sites, un hôtel complet au moment de payer fait échouer tout le voyage. Rihla cherche un équivalent dans la limite fixée par le client. Et si l'hôtel ferme **après** le paiement, le voyage se répare seul, aux frais de l'agence.

## La démonstration en vidéo

[![Regarder la démonstration, 1 min 36](docs/images/video.png)](https://github.com/H-oussem/Agence_Rihla/blob/main/docs/Rihla_demo.mp4)

Un clic sur l'image ouvre la vidéo (1 min 36, avec musique). On peut aussi [la télécharger en Full HD](https://github.com/H-oussem/Agence_Rihla/raw/main/docs/Rihla_demo_HD.mp4) (33 Mo).

[Visite](#visite-en-images) · [Architecture](#architecture) · [Réservation](#la-réservation-et-ses-échecs) · [Démarrer](#démarrer) · [Démonstration](#la-démonstration-en-sept-étapes) · [API](#lapi) · [Tests](#tests) · [Équipe](#équipe) · [Rapport](rapport/Rapport_Rihla.docx)

| Ce que demande le projet | Où le trouver |
|---|---|
| Couches model / service / resource | Chaque service REST, avec sa classe `RestRouter` |
| JPA/Hibernate et `persistence.xml` | Les huit services, chacun avec sa propre base |
| GET, POST, PUT, DELETE en JSON | [L'API](#lapi) |
| SOAP hérité et ses fautes | `paiement-soap` et `facturation-soap` |
| Saga et compensation | [La réservation et ses échecs](#la-réservation-et-ses-échecs) |
| Collection Postman | [`postman/`](postman), 81 requêtes et 138 vérifications |

## Visite en images

### Choisir

Les portes s'ouvrent devant le curseur. Chacune affiche le prix du moment pour les dates choisies.

![Page d'accueil : dates, six portes avec leur prix](docs/images/accueil.png)

Le tableau des départs lit les vrais vols de `vol-service`. Si `hotel-service` tombe, il continue de fonctionner.

![Tableau des départs à clapets](docs/images/departs.png)

| Une ville | Un budget |
|---|---|
| ![Page de Barcelone](docs/images/ville.png) | ![Les portes que le budget peut ouvrir](docs/images/budget.png) |
| Repères, heure locale et prix du séjour | Seules les villes possibles s'ouvrent |

### Voyager, même quand un hôtel est complet

Mercure Taksim n'avait plus de chambre. Hilton Garden Inn l'a remplacé, le vol et la voiture n'ont pas bougé, et le client paie 68 DT de moins.

![Le fil du voyage avec l'hôtel remplacé](docs/images/voyage-repare.png)

| Le client garde le dernier mot | Son carnet de voyage |
|---|---|
| ![Trois hôtels équivalents au choix](docs/images/choix.png) | ![Cartes d'embarquement et bons](docs/images/carnet.png) |
| Un autre équivalent ? L'agence règle la différence | Billets, bons, agenda `.ics` et valise à cocher |

### Voir la SOA travailler

La **Régie** montre le voyage comme une étoffe sur un métier à tisser : un fil par service, un rang par étape. C'est un diagramme de séquence qui se dessine pendant la réservation.

![La régie : huit fils, un par service](docs/images/regie.png)

| Coulisses | Espace agence |
|---|---|
| ![Panneau Coulisses à côté du voyage](docs/images/coulisses.png) | ![Dossiers à traiter par un agent](docs/images/espace-agence.png) |
| Provoquer une panne et lire les requêtes HTTP | Reprendre à la main ce qui n'a pas pu être réparé |

## Architecture

![agence-web appelle voyage-service, qui orchestre les services REST et SOAP ; chaque service a sa base](docs/images/architecture.png)

- **Six services REST**, sur Tomcat, et **deux services SOAP** qui jouent les systèmes existants de la banque et de la comptabilité.
- **Une base par service.** Aucun service ne lit la base d'un autre.
- **`voyage-service` orchestre.** Les autres ne s'appellent pas entre eux.
- **Les événements** préviennent les abonnés sans faire attendre le client.

| Service | Type | Adresse | Base |
|---|---|---|---|
| client-service | REST, comptes et jetons JWT | http://localhost:8080/client-service/api/clients | bd_clients |
| vol-service | REST | http://localhost:8080/vol-service/api/vols | bd_vols |
| hotel-service | REST | http://localhost:8080/hotel-service/api/hotels | bd_hotels |
| voiture-service | REST | http://localhost:8080/voiture-service/api/voitures | bd_voitures |
| voyage-service | REST, orchestrateur, consommateur d'événements | http://localhost:8080/voyage-service/api/voyages | bd_voyages |
| notification-service | Consommateur d'événements, REST | http://localhost:8080/notification-service/api/notifications | bd_notifications |
| paiement-soap | SOAP | http://localhost:8888/ws/paiement?wsdl | bd_paiements |
| facturation-soap | SOAP | http://localhost:8889/ws/facturation?wsdl | bd_factures |
| agence-web | Interface | http://localhost:8080/agence-web/ | aucune |

`commun` n'est pas un service : c'est une petite bibliothèque technique (configuration, JPA, erreurs JSON, jetons JWT). Elle ne contient aucune règle métier.

## La réservation et ses échecs

Réserver les trois offres, payer, confirmer, facturer. À chaque étape, `voyage-service` sait revenir en arrière.

![Séquence : l'hôtel complet est remplacé, puis le voyage est payé et confirmé](docs/images/sequence-remplacement.png)

| Ce qui arrive | Ce que fait Rihla | Réponse |
|---|---|---|
| Une offre est complète | La remplace par l'équivalent le plus proche | 201 |
| Aucun équivalent | Libère ce qui était réservé | 409 |
| Carte refusée ou solde trop faible | Libère les trois réservations | 409 |
| Panne de la banque | Libère les trois réservations | 500 |
| La banque débite mais ne répond pas | Demande le remboursement | 503 |
| La facturation ne répond pas | Réessaie, garde le voyage, prévient un agent | 201 |
| Une offre ferme après le paiement | Répare le voyage, l'agence paie la différence | événement |
| Réparation impossible | Passe le dossier à un agent et prévient le client | `A_TRAITER` |

<details>
<summary>Séquence : la banque refuse, tout est défait</summary>

![Séquence du refus de paiement et de la compensation](docs/images/sequence-refus.png)

</details>

<details>
<summary>Séquence : l'hôtel ferme après le paiement</summary>

![Séquence de la réparation après paiement](docs/images/sequence-fermeture.png)

</details>

## Démarrer

Il faut :

- JDK **1.8** (JAX-WS a été retiré des JDK 11 et suivants) ;
- Tomcat **8** ;
- MySQL ou MariaDB (XAMPP, WAMP) sur le port 3306 ;
- Maven, ou Eclipse qui le contient déjà ;
- les ports **8080**, **8888** et **8889** libres.

Les bases et les tables se créent seules au premier démarrage.

### Sous Windows

1. Démarrer MySQL.
2. Définir `JAVA_HOME` (JDK 1.8) et `CATALINA_HOME`. Sans `CATALINA_HOME`, le script prend `C:\xampp\tomcat`.
3. Double-cliquer sur `demarrer.bat` et taper le mot de passe MySQL de `root` (vide s'il n'y en a pas). Il n'est pas enregistré.
4. Le script ouvre http://localhost:8080/agence-web/ quand les huit services répondent.

`arreter.bat` arrête tout. `demarrer.bat rapide`, dans un terminal, démarre sans recompiler.

Tomcat vient de XAMPP, mais ses réglages, ses journaux et les applications restent dans le dossier `tomcat` du projet.

<details>
<summary>Avec Eclipse</summary>

1. File, Import, **Existing Maven Projects**, choisir ce dossier, tout cocher.
2. Window, Preferences, Java, Installed JREs : choisir un **JDK 1.8**.
3. Clic droit sur `agence-rihla`, Run As, **Maven install**. La première fois, Maven télécharge les bibliothèques.
4. Dans `paiement-soap`, puis dans `facturation-soap`, clic droit sur `SOAPPublisher`, Run As, **Java Application**. Laisser les deux consoles ouvertes.
5. Copier les sept fichiers `target/*.war` dans le dossier `webapps` de Tomcat et démarrer Tomcat. `demarrer.bat` fait ces étapes 4 et 5.

</details>

### Comptes et cartes de démonstration

| Compte | Mot de passe | Rôle |
|---|---|---|
| amira@exemple.tn | amira2026 | CLIENT : réserve et voit ses propres voyages |
| agent@exemple.tn | agent2026 | AGENT : gère les offres et les voyages en difficulté |

| Carte de démonstration | Réponse de la banque |
|---|---|
| 4000000000000001 | acceptée, solde remis à 500 000 DT à chaque démarrage de la banque |
| 4000000000000002 | faute SOAP `FondsInsuffisantFault`, donc 409 et tout est libéré |
| 4000000000000500 | panne technique, donc 500 et tout est libéré |

## La démonstration en sept étapes

1. Pousser une porte, puis « Choisir moi-même » : un vol, un hôtel et une voiture.
2. Ouvrir **Coulisses**, entrer comme agent de démonstration et cliquer sur « Vendre les chambres restantes ».
3. Continuer, entrer comme Amira et payer : un autre hôtel remplace celui qui est complet.
4. Toujours dans Coulisses, « Fermer cet hôtel » : le voyage déjà payé se répare sous vos yeux.
5. Sous le fil, garder ce remplacement ou en préférer un autre.
6. Ouvrir **Régie**, « Lancer un voyage », puis « Couper le fil » de la Banque et recommencer : tout est libéré, rien n'est débité.
7. « Tout remettre en état » renoue les fils et rouvre les offres.

Couper un fil n'arrête pas le service : `voyage-service` refuse de l'appeler, comme s'il ne répondait plus. Un redémarrage rétablit tout.

<details>
<summary>Toutes les pages</summary>

| Page | Ce qu'elle montre |
|---|---|
| **Destinations** | Un budget total ouvre les portes des villes possibles et propose le voyage le plus confortable pour cette somme |
| Page d'une ville | Repères, heure locale, prix de départ et hôtels libres aux dates choisies |
| **Carnet de voyage** (depuis un voyage prêt) | Cartes d'embarquement, bons d'hôtel et de voiture, impression, fichier d'agenda `.ics`, valise à cocher |
| **Messages** (menu du client) | Les e-mails simulés de `notification-service`, avec les nouveaux en évidence |
| **Profil et passeport** | Nom, téléphone et mot de passe à modifier (PUT), un tampon par ville visitée |
| Espace agence, **Chiffres** | Ventes par destination, voyages sauvés, montants remboursés, échecs par service, export CSV |
| Espace agence, **Catalogue** | Ajouter (POST), modifier ou fermer (PUT) et supprimer (DELETE) un vol, un hôtel ou une voiture |

Ces pages n'ajoutent aucun service : elles appellent les API existantes. Une offre réservée ne se supprime pas (409), il faut la fermer, et les voyages concernés se réparent.

</details>

## L'API

### Se connecter

`POST /api/sessions` renvoie un jeton JWT valable deux heures. Il se met ensuite dans l'en-tête `Authorization`.

```
POST http://localhost:8080/client-service/api/sessions
Content-Type: application/json

{ "email": "amira@exemple.tn", "motDePasse": "amira2026" }
```

```
Authorization: Bearer eyJhbGciOiJIUzI1NiIs...
```

- Lire les offres : ouvert à tous.
- Réserver, lire ou annuler un voyage : son client, ou un agent.
- Créer, modifier ou fermer une offre : un agent.
- Sans jeton, ou avec un jeton expiré : **401**. Avec un jeton qui n'a pas le droit : **403**.

Le secret qui signe les jetons se change avec la variable d'environnement `JWT_SECRET`, la même pour tous les services.

### Les opérations

`vols`, `hotels` et `voitures` ont les mêmes URI. Exemple avec les hôtels :

| Méthode | URI | Succès | Refus possibles |
|---|---|---|---|
| GET | `/api/hotels` | 200 | |
| GET | `/api/hotels?ville=Rome&debut=2027-03-10&fin=2027-03-14&voyageurs=2` | 200, offres libres avec leur montant | 400 |
| GET | `/api/hotels/{id}` | 200 | 404 |
| POST | `/api/hotels` | 201 et `Location` | 400 |
| PUT | `/api/hotels/{id}` | 200 | 400, 404 |
| DELETE | `/api/hotels/{id}` | 204 | 404, 409 si réservé |
| POST | `/api/hotels/{id}/reservations` | 201 et `Location` | 400, 404, 409 si complet ou fermé |
| PUT | `/api/reservations/{id}` | 200 | 404, 409 si expirée |
| DELETE | `/api/reservations/{id}` | 204 | |

| Méthode | URI de voyage-service | Succès | Refus possibles |
|---|---|---|---|
| POST | `/api/voyages` | 201 et `Location` | 400, 409, 500 (panne de la banque), 503 (service arrêté) |
| GET | `/api/voyages` | 200, ceux du client connecté | 401 |
| GET | `/api/voyages/{id}`, `/{id}/prestations`, `/{id}/etapes`, `/{id}/facture` | 200 | 401, 403, 404 |
| DELETE | `/api/voyages/{id}` | 204, voyage remboursé | 403, 404, 409 |
| POST | `/api/voyages/{id}/reparations` (agent) | 200, voyage réparé | 403, 409 |
| POST | `/api/voyages/{id}/facture` (agent) | 201 | 403, 409, 503 |
| GET | `/api/voyages/{id}/prestations/{prestationId}/equivalents` | 200, l'offre gardée puis deux autres au plus | 403, 404, 409 |
| PUT | `/api/voyages/{id}/prestations/{prestationId}` | 200, le client a choisi : `{"offreId": 4}` | 403, 404, 409, 503 |
| GET | `/api/coupures` (agent) | 200, liaisons coupées | 403 |
| PUT, DELETE | `/api/coupures/{service}` (agent) | 204, liaison coupée ou rétablie | 403, 404 |
| POST | `/api/evenements` | 202 | 400 |
| GET | `/api/services` | 200, état de chaque service | |

Toutes les erreurs ont la même forme :

```json
{ "code": "HOTEL_COMPLET", "message": "Il ne reste pas assez de chambres à Mercure Taksim pour ces dates." }
```

### Réserver un voyage

```
POST http://localhost:8080/voyage-service/api/voyages
Content-Type: application/json
Authorization: Bearer (jeton d'Amira)

{
  "debut": "2027-03-10",
  "fin": "2027-03-14",
  "voyageurs": 2,
  "volId": 4,
  "hotelId": 8,
  "voitureId": 7,
  "supplementMax": 200,
  "numeroCarte": "4000000000000001"
}
```

`supplementMax` est ce que le client accepte de payer en plus si une offre doit être remplacée.

## Tests

- **Postman** : importer [`postman/Rihla.postman_collection.json`](postman/Rihla.postman_collection.json), puis Run collection. 81 requêtes, 138 vérifications, dans l'ordre. Les jetons se remplissent seuls.
- **JUnit** : `ChoixRemplacementTest` vérifie la règle de remplacement, `JetonTest` la signature des jetons. Ils sont lancés par `mvn package`.

## Équipe

| Membre | Services et tâches |
|---|---|
| Houssem Sassi | voyage-service (saga, remplacement, réparation, choix du client), paiement-soap, facturation-soap, la régie et l'espace agence (dossiers, chiffres, catalogue), tests Postman des voyages et des services SOAP |
| Nour El Houda Jaziri | client-service (comptes et JWT), vol-service, hotel-service, voiture-service, notification-service, l'interface du client (villes, budget, réservation, carnet, messages, profil), tests Postman de ces services, README |

## En cas de problème

- **Port 8080 déjà pris par Oracle** : dans un PowerShell administrateur, `Stop-Service OracleXETNSListener`, puis `Start-Service OracleXETNSListener` après la démonstration.
- **Access denied for user 'root'** : définir `DB_PASSWORD` avant de lancer Tomcat et les deux services SOAP. `demarrer.bat` le demande.
- **Aucune offre ne s'affiche** : MySQL a démarré après Tomcat, donc les données de départ n'ont pas été insérées. Relancer Tomcat.
- **Un service SOAP est « arrêté » dans Coulisses** : le relancer une fois MySQL démarré.
- **Impossible de se connecter avec les comptes de démonstration** : des bases d'une version précédente existent. Supprimer les bases `bd_*` et relancer.
- **Address already in use** : un autre programme utilise le port 8080, 8888 ou 8889.
