# Cynemma, application principale

`cynemma/` est l’application Web Jakarta Servlet/JSP qui gère les films, les
séances, les comptes et les réservations. Elle produit le WAR `cinema.war`.
Le module possède son code et son déploiement Maven indépendamment de l’API et
du SDK client.

## Technologies

- Java 21 et Maven
- Jakarta Servlet 6.1, JSP et JSTL
- JPA avec Hibernate, MySQL et JDBC
- Tomcat compatible avec les API Jakarta utilisées
- SDK `fr.turgot:cynemma-api-client` pour les appels serveur à serveur

## Prérequis

- JDK 21 ou ultérieur et Maven
- MySQL configuré selon [`init_database.sql`](init_database.sql)
- Une DataSource JNDI `java:comp/env/jdbc/cynema` configurée dans le conteneur
- Le JAR SDK installé dans le dépôt Maven local, ou publié dans un dépôt Maven

Pour une première compilation à partir de la racine du dépôt, installez le SDK
puis construisez l’application :

```bash
mvn -f cynemma-api-client/pom.xml clean install
mvn -f cynemma/pom.xml clean verify
```

Le WAR est créé dans `target/cinema.war`. Les variables de configuration
serveur-à-serveur et JWT sont décrites dans le [guide de l’API](../API/README.md).
Le module principal nécessite `CYNEMMA_API_BASE_URL` et
`CYNEMMA_JWT_PRIVATE_KEY` lorsque ses fonctions d’intégration TMDB sont
utilisées.

## Structure

```text
cynemma/
├── pom.xml
├── init_database.sql
├── docs/diagrams/       diagrammes métier et UML
└── src/
    ├── main/java/       servlets, DAO, entités, services et utilitaires
    ├── main/resources/  configuration JPA
    ├── main/webapp/     JSP, CSS et descripteur web
    └── test/java/       tests unitaires
```

Les détails du produit, les parcours utilisateur et les prérequis communs sont
présentés dans le [README du dépôt](../README.md). La référence des routes est
dans [`docs/API`](../docs/API/README.md), et les diagrammes sont indexés dans
[`docs/README.md`](docs/README.md).
