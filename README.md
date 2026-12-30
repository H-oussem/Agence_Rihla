# Rihla, agence de voyages en ligne

Projet SOA de **Houssem Sassi** et **Nour El Houda Jaziri**, TD1-TP1, 3ème année LI, ESST Hammam Sousse.

Un voyage réunit un vol, un hôtel et une voiture. Si l'un des trois n'est plus disponible, l'agence le remplace par un équivalent et garde les deux autres. Si un hôtel ferme après le paiement, le voyage se répare seul. Quand rien ne le remplace, un agent reprend le dossier.

## Ce qu'il faut

- JDK **1.8** (JAX-WS a été retiré des JDK 11 et suivants)
- Tomcat **8** sur le port 8080
- MySQL ou MariaDB (XAMPP, WAMP) sur le port 3306
- Maven, ou Eclipse qui le contient déjà

Les ports 8888 et 8889 doivent être libres pour les deux services SOAP. Les bases et les tables se créent seules au premier démarrage.

## Démarrer sous Windows

1. Démarrer MySQL.
2. Définir `JAVA_HOME` (JDK 1.8) et `CATALINA_HOME`. Sans `CATALINA_HOME`, le script prend `C:\xampp\tomcat`.
3. Double-cliquer sur `demarrer.bat` et taper le mot de passe MySQL de `root` (vide s'il n'y en a pas).
4. Ouvrir http://localhost:8080/agence-web/

## Le jour de la démonstration, sur cet ordinateur

1. Libérer le port 8080, pris par Oracle. Dans un PowerShell administrateur : `Stop-Service OracleXETNSListener`.
2. Double-cliquer sur `demarrer.bat` et taper le mot de passe MySQL de `root`. Il n'est pas enregistré.
3. Attendre : le script ouvre l'interface quand les huit services répondent.
4. À la fin, lancer `arreter.bat`, puis `Start-Service OracleXETNSListener` pour remettre Oracle.

`demarrer.bat rapide` (dans un terminal) démarre sans recompiler. Après une modification du code, utiliser `demarrer.bat` seul.

Tomcat vient de XAMPP, mais ses réglages, ses journaux et les applications sont dans le dossier `tomcat` du projet. Le manager de Tomcat n'y est pas : pour montrer un service en panne, utiliser la page **Régie**, ou fermer la fenêtre « Facturation SOAP » ou « Banque SOAP ».

## Démarrer avec Eclipse

1. File, Import, **Existing Maven Projects**, choisir ce dossier, tout cocher.
2. Window, Preferences, Java, Installed JREs : choisir un **JDK 1.8**.
3. Clic droit sur `agence-rihla`, Run As, **Maven install**. La première fois, Maven télécharge les bibliothèques.
4. Dans `paiement-soap`, puis dans `facturation-soap`, clic droit sur `SOAPPublisher`, Run As, **Java Application**. Laisser les deux consoles ouvertes.
5. Copier les sept fichiers `target/*.war` dans le dossier `webapps` de Tomcat et démarrer Tomcat. `demarrer.bat` fait ces étapes 4 et 5.

## Comptes de démonstration

| Compte | Mot de passe | Rôle |
|---|---|---|
| amira@exemple.tn | amira2026 | CLIENT : réserve et voit ses propres voyages |
| agent@exemple.tn | agent2026 | AGENT : gère les offres et les voyages en difficulté |

## Les services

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

## Se connecter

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

## Les opérations REST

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

## Exemple : réserver un voyage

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

| Carte de démonstration | Réponse de la banque |
|---|---|
| 4000000000000001 | acceptée, solde remis à 500 000 DT à chaque démarrage de la banque |
| 4000000000000002 | faute SOAP `FondsInsuffisantFault`, donc 409 et tout est libéré |
| 4000000000000500 | panne technique, donc 500 et tout est libéré |

## Tests

- **Postman** : importer `postman/Rihla.postman_collection.json`, puis Run collection. 81 requêtes, 138 vérifications, dans l'ordre. Les jetons se remplissent seuls.
- **JUnit** : `ChoixRemplacementTest` vérifie la règle de remplacement, `JetonTest` la signature des jetons. Ils sont lancés par `mvn package`.

## Démonstration rapide

1. Pousser une porte pour entrer dans une ville, puis « Choisir moi-même » : un vol, un hôtel et une voiture. Les offres se trient et se filtrent.
2. Ouvrir **Coulisses**, entrer comme agent de démonstration et cliquer sur « Vendre les chambres restantes ».
3. Continuer, entrer comme Amira et payer : un autre hôtel remplace celui qui est complet.
4. Toujours dans Coulisses, « Fermer cet hôtel » : le voyage déjà payé se répare sous vos yeux.
5. Sous le fil, le client peut garder ce remplacement ou en préférer un autre. L'agence paie la différence.
6. **Espace agence** (en bas de page) : les voyages que le système n'a pas pu réparer seul.
7. « Rouvrir toutes les offres fermées » remet tout en place.

### Les autres pages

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

### La régie

La page **Régie** montre le voyage comme une étoffe sur un métier à tisser : un fil par service, un rang par étape du journal. C'est un diagramme de séquence qui se dessine pendant la réservation (les étapes sont réelles, leur affichage est ralenti).

1. Ouvrir **Régie**, entrer comme agent, choisir une ville, « Lancer un voyage ».
2. « Fermer » l'hôtel : le rang casse, puis un autre hôtel est noué.
3. « Couper le fil » de la Banque et relancer un voyage : tout est libéré, rien n'est débité.
4. « Couper le fil » des Factures : le voyage est confirmé, un agent fera la facture plus tard.
5. « Tout remettre en état » renoue les fils et rouvre les offres.

Couper un fil n'arrête pas le service : `voyage-service` refuse de l'appeler et se comporte comme s'il ne répondait plus. Un redémarrage rétablit tout.

## En cas de problème

- **Access denied for user 'root'** : définir `DB_PASSWORD` avant de lancer Tomcat et les deux services SOAP. `demarrer.bat` le demande.
- **Aucune offre ne s'affiche** : MySQL a démarré après Tomcat, donc les données de départ n'ont pas été insérées. Relancer Tomcat.
- **Un service SOAP est « arrêté » dans Coulisses** : le relancer une fois MySQL démarré.
- **Impossible de se connecter avec les comptes de démonstration** : des bases d'une version précédente existent. Supprimer les bases `bd_*` et relancer.
- **Address already in use** : un autre programme utilise le port 8080, 8888 ou 8889.
