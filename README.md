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

## Structure

```text
banque-service/
├── pom.xml
├── mvnw / mvnw.cmd
├── exemples/requetes.graphql
└── src/
    ├── main/
    │   ├── java/com/example/banque/
    │   │   ├── BanqueServiceApplication.java
    │   │   ├── entities/        Compte, Transaction, TypeCompte, TypeTransaction
    │   │   ├── repositories/    CompteRepository, TransactionRepository
    │   │   ├── dto/             CompteRequest, TransactionRequest, statistiques
    │   │   ├── service/         BanqueService
    │   │   ├── exceptions/      GraphQLExceptionHandler
    │   │   └── web/             CompteControllerGraphQL
    │   └── resources/
    │       ├── application.properties
    │       └── graphql/schema.graphqls
    └── test/java/com/example/banque/BanqueGraphQLTest.java
```

## Requêtes à tester dans GraphiQL

Les opérations sont regroupées dans `exemples/requetes.graphql`. Copier une opération à la fois dans GraphiQL, ou utiliser les opérations nommées.

### Tous les comptes

```graphql
query {
  allComptes { id solde dateCreation type }
}
```

### Compte identifié et variable

```graphql
query ($id: ID) {
  compteById(id: $id) { id type solde }
}
```

Dans **Variables**, saisir `{"id": "1"}`. GraphQL sérialise normalement un champ ID comme chaîne (par exemple "1").

### Créer un compte

```graphql
mutation {
  saveCompte(compte: {solde:1500.0, dateCreation:"2024/11/18", type:COURANT}) {
    id solde dateCreation type
  }
}
```

### Statistiques des soldes

```graphql
query {
  totalSolde { count sum average }
}
```

Après la création précédente sur la base initiale : count = 3, sum = 6000, average = 2000.

### Ajouter une transaction

```graphql
mutation {
  addTransaction(transaction:{compteId:1,montant:500.0,date:"2024/11/18",type:DEPOT}) {
    id montant type compte { id solde }
  }
}
```

Le solde du compte 1 passe de 1500 à 2000 DH. Si l'on exécute ensuite un retrait de 200 DH, son solde passe à 1800 DH.

```graphql
query {
  compteTransactions(id:1) { id montant date type }
  allTransactions { id montant date type compte { id } }
  transactionStats { count sumDepots sumRetraits }
}
```

Après un dépôt de 500 et un retrait de 200 (dans cet ordre), transactionStats retourne count = 2, sumDepots = 500, sumRetraits = 200.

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

### Validation réalisée

- Compilation Maven du projet : BUILD SUCCESS.
- 8 tests Spring Boot + MockMvc : 0 échec, 0 erreur.
- 12 requêtes et mutations vérifiées sur le JAR démarré avec Tomcat ; les pages GraphiQL et H2 répondent en HTTP 200.
- Les réponses réelles et le script d'intégration sont dans `validation/`.

Les tests HTTP créent et modifient des données de démonstration. Pour reproduire la séquence, redémarrer d'abord la base H2 (arrêter puis relancer l'application) et lancer `python validation/verify_http.py`.
