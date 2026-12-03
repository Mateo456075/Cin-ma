# Cynemma API Client SDK

**Bibliothèque cliente Java officielle de l’API REST Cynemma.**

Le module `cynemma-api-client` fournit aux applications Java une interface typée pour appeler l’API Cynemma. Il centralise les requêtes HTTP, l’envoi des jetons Bearer JWT, la lecture des réponses et la gestion des erreurs.

## Sommaire

- [Présentation](#présentation)
- [Prérequis](#prérequis)
- [Installation](#installation)
- [Fonctionnalités et endpoints](#fonctionnalités-et-endpoints)
- [Documentation](#documentation)
- [Compilation](#compilation)

## Présentation

Le SDK est distribué sous forme de bibliothèque Java au format JAR. Il propose des services dédiés à la santé de l’API, aux bandes-annonces et aux films TMDB.

## Prérequis

| Composant | Version |
| --- | --- |
| Java | 21 ou supérieur |
| Maven | Version compatible avec le projet |
| API Cynemma | Accessible depuis l’application cliente |

## Installation

### Compiler et installer le SDK

Depuis le répertoire `cynemma-api-client`, lancez :

```bash
mvn clean install
```

Maven compile le projet, exécute les tests configurés et installe le JAR dans le dépôt Maven local.

### Ajouter la dépendance Maven

Dans le `pom.xml` du projet consommateur, ajoutez :

```xml
<dependency>
    <groupId>fr.turgot</groupId>
    <artifactId>cynemma-api-client</artifactId>
    <version>1.0.0</version>
</dependency>
```

| Propriété | Valeur |
| --- | --- |
| Group ID | `fr.turgot` |
| Artifact ID | `cynemma-api-client` |
| Version | `1.0.0` |
| Packaging | `jar` |
| Java cible | 21+ |

## Fonctionnalités et endpoints

| Méthode | Endpoint | Accès | Méthode du SDK |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Public | `client.health().checkHealth()` |
| `GET` | `/api/trailer?film={titre}&year={année}` | Public | `client.trailers().getTrailer(film, year)` |
| `GET` | `/api/internal/tmdb/now-playing` | JWT, rôle `EMPLOYE` | `client.tmdb().getNowPlaying()` |
| `GET` | `/api/internal/tmdb/movies/{tmdbId}` | JWT, rôle `EMPLOYE` | `client.tmdb().getMovieDetails(tmdbId)` |
| `GET` | `/api/internal/tmdb/movies/{tmdbId}/poster` | JWT, rôle `EMPLOYE` | `client.tmdb().downloadPoster(tmdbId)` |
| `POST` | `/api/internal/tmdb/movies/{tmdbId}/trailer-cache` | JWT, rôle `EMPLOYE` | `client.tmdb().cacheTrailer(tmdbId, titre)` |

Les endpoints TMDB protégés attendent un jeton JWT valide avec les autorisations requises par l’API. Le SDK permet de fournir ce jeton au client ou aux appels concernés. Consultez le guide d’authentification pour le détail.

Le téléchargement d’affiche retourne les données de l’image sous forme de tableau d’octets. L’API accepte les formats JPEG et PNG.

## Documentation

| Document | Description |
| --- | --- |
| [Utilisation](docs/UTILISATION.md) | Création du client et exemples d’appels. |
| [Authentification et sécurité réseau](docs/AUTHENTIFICATION.md) | Fourniture des jetons JWT et configuration des URL. |
| [Exceptions](docs/EXCEPTIONS.md) | Erreurs HTTP et réseau exposées par le client. |
| [Architecture](docs/ARCHITECTURE.md) | Organisation interne du SDK et déroulement d’une requête. |

## Compilation

Pour compiler le module et vérifier le projet :

```bash
mvn clean verify
```

Pour installer le JAR dans le dépôt Maven local :

```bash
mvn clean install
```

---

**Projet :** Cynemma

**Module :** `cynemma-api-client`

**Type :** bibliothèque cliente Java (SDK)

**Statut :** en cours de développement
