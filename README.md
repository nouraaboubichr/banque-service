# Banque Service — TP Spring Boot GraphQL

Gestion de comptes bancaires et de transactions avec Spring Boot 3.5.0, Java 17+, Maven, Spring GraphQL, Spring Data JPA, H2 et Lombok.

Le projet possède la même structure et les mêmes dépendances qu'un projet Maven généré par Spring Initializr. Il peut être importé directement dans IntelliJ IDEA, Eclipse ou VS Code.

## Démarrage

1. Extraire le ZIP.
2. Ouvrir le dossier banque-service dans IntelliJ IDEA (importer le pom.xml).
3. Choisir JDK 17 (ou une version compatible, par exemple JDK 21).
4. Recharger les dépendances Maven.
5. Lancer `BanqueServiceApplication`.

Alternative en terminal :

```bash
./mvnw spring-boot:run
```

Windows PowerShell :

```powershell
.\mvnw.cmd spring-boot:run
```

Avec Maven installé : `mvn spring-boot:run`.

- GraphiQL : http://localhost:8082/graphiql
- Endpoint GraphQL (POST JSON) : http://localhost:8082/graphql
- Console H2 : http://localhost:8082/h2-console
- JDBC URL : jdbc:h2:mem:banque
- Utilisateur : sa
- Mot de passe : vide

Arrêter toute autre application utilisant le port 8082. La base H2 est volatile et deux comptes fictifs (1 500 DH et 3 000 DH) sont créés à chaque démarrage.

**TP local uniquement :** GraphiQL et la console H2 sont activés sans authentification pour les exercices. Ne pas déployer cette configuration sur Internet ni utiliser de données bancaires réelles.


### Vérification dans H2

```sql
SELECT * FROM COMPTE;
SELECT * FROM TRANSACTIONS;
```

### Exceptions

```graphql
query { compteById(id:42) { id } }
```

Le message est "Compte 42 not found", avec classification NOT_FOUND. Les erreurs de saisie sont BAD_REQUEST et les erreurs inattendues ne divulguent pas le détail interne.

## Choix d'implémentation et corrections de l'énoncé

- Les montants sont stockés en BigDecimal (deux décimales), tout en gardant le type Float du schéma GraphQL fourni.
- LocalDate remplace Date : le contrôle des dates est strict et les deux séparateurs de l'énoncé (- et /) sont acceptés. L'API retourne yyyy-MM-dd.
- Le champ optionnel id de CompteRequest permet de modifier un compte, car sans identifiant la mutation d'origine ne pouvait que créer un compte.
- Après la première transaction d'un compte, une modification directe de son solde est refusée ; utiliser addTransaction afin que l'historique et le solde restent cohérents.
- Les montants de transactions doivent être strictement positifs. Un retrait supérieur au solde disponible est refusé.
- Compte et transaction sont enregistrés dans une même transaction JPA. Un verrou d'écriture empêche deux opérations simultanées de perdre une mise à jour. Les statistiques n'additionnent pas deux fois les transactions : totalSolde utilise le solde actuel.
- Les transactions sont persistées dans TRANSACTIONS. La relation ManyToOne possède une clé étrangère vers COMPTE. Les lectures GraphQL de transactions chargent leur compte via EntityGraph.
- Le schéma garde id nullable dans compteById et compteTransactions pour permettre la syntaxe query($id: ID) de l'énoncé. Un id absent est signalé par une erreur applicative.

## Tests

```bash
./mvnw clean test
```

Sous Windows : `mvnw.cmd clean test`.

Les tests Spring Boot + MockMvc exécutent les requêtes et mutations GraphQL via le vrai service Spring et H2, et vérifient également les erreurs, les statistiques vides et la mise à jour du solde.
<img width="508" height="353" alt="image" src="https://github.com/user-attachments/assets/cc5341d3-6d0e-41bf-acff-72717679b481" />
<img width="499" height="338" alt="image" src="https://github.com/user-attachments/assets/b61d0f62-d1df-4a7d-86fc-1cb63a5a2aa4" />
<img width="545" height="350" alt="image" src="https://github.com/user-attachments/assets/8a29ccce-f290-45df-8962-d1bbd4aec675" />
<img width="543" height="356" alt="image" src="https://github.com/user-attachments/assets/02a2b736-e6c4-4832-bea4-06d0a371568a" />




