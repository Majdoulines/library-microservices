# 📚 Bibliothèque intelligente : architecture microservices

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5-6DB33F?logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2025.0-6DB33F?logo=spring&logoColor=white)
![Kafka](https://img.shields.io/badge/Apache%20Kafka-3.9-231F20?logo=apachekafka)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.13-FF6600?logo=rabbitmq&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![JWT](https://img.shields.io/badge/Security-JWT-000000?logo=jsonwebtokens)

Application de gestion d'un catalogue de livres et des emprunts. Un utilisateur peut emprunter un livre s'il reste un exemplaire disponible. Chaque emprunt, chaque retour et chaque retard déclenche automatiquement une notification par e-mail.

> Projet réalisé dans le cadre du module **Architecture Microservices** (sujet 3 : application de gestion de bibliothèque intelligente).

**Stack :** Java 17 · Spring Boot 3.5 · Spring Cloud 2025.0 (Gateway, Eureka, LoadBalancer, Contract) · Spring Security (JWT HS256) · WebFlux + R2DBC · Kafka · RabbitMQ · H2 · Docker Compose

## 🚀 Démarrage rapide

```bash
git clone https://github.com/<votre-compte>/library-microservices.git
cd library-microservices
mvn clean install
docker compose up --build
```

Ensuite : **http://localhost:8761** (Eureka : 5 services enregistrés), puis importer `Bibliotheque.postman_collection.json` dans Postman.

## 📑 Sommaire

1. [Couverture du cahier des charges](#1-couverture-du-cahier-des-charges)
2. [Architecture](#2-architecture)
3. [Sécurité (JWT)](#3-sécurité-jwt)
4. [Test de contrat](#4-test-de-contrat-spring-cloud-contract)
5. [Lancer le projet](#5-lancer-le-projet)
6. [Scénario de démonstration](#6-scénario-de-démonstration)
7. [Structure](#7-structure)
8. [Pistes d'amélioration](#8-pistes-damélioration)

---

## 1. Couverture du cahier des charges

| Exigence | Où dans le projet |
|---|---|
| ≥ 3 microservices | `auth-service`, `book-service`, `loan-service`, `notification-service` |
| API REST | Contrôleurs REST dans chaque service (`/auth`, `/api/books`, `/api/loans`, `/api/notifications`) |
| 1 Gateway | `gateway-service` (Spring Cloud Gateway, routes `lb://` dans `RoutesConfig`) |
| 1 Discovery | `discovery-service` (Eureka Server, port 8761) |
| JWT obligatoire | Émis par `auth-service` (`JwtService`), validé dans la gateway (`SecurityConfig` : resource server réactif) |
| Communication asynchrone | **Kafka** : `loan-service` → `notification-service` (topic `loan-events`)<br>**RabbitMQ** : `loan-service` → `book-service` (queue `book.returned.queue`) |
| 1 service WebFlux | `book-service` : WebFlux + R2DBC entièrement réactif, avec un flux SSE temps réel `/api/books/stream` |
| 1 test de contrat | Spring Cloud Contract : contrats Groovy dans `book-service` (producteur), `BookClientContractTest` dans `loan-service` (consommateur) |

---

## 2. Architecture

```mermaid
flowchart LR
    C[Client / Postman] -->|JWT Bearer| GW[gateway-service :8080]
    GW -->|/auth/**| AUTH[auth-service :8081]
    GW -->|/api/books/**| BOOK[book-service :8082<br/>WebFlux + R2DBC]
    GW -->|/api/loans/**| LOAN[loan-service :8083]
    GW -->|/api/notifications/**| NOTIF[notification-service :8084]

    LOAN -- "REST synchrone (lb://book-service)<br/>PUT /api/books/{id}/reserve" --> BOOK
    LOAN -- "Kafka : loan-events<br/>LOAN_CREATED / RETURNED / OVERDUE" --> K[(Kafka)]
    K --> NOTIF
    LOAN -- "RabbitMQ : book.returned" --> R[(RabbitMQ)]
    R --> BOOK
    NOTIF -- SMTP --> MAIL[Mailpit :8025]

    EUR[discovery-service<br/>Eureka :8761]
    GW -.-> EUR
    AUTH -.-> EUR
    BOOK -.-> EUR
    LOAN -.-> EUR
    NOTIF -.-> EUR
```

### Rôle de chaque service

| Service | Port | Rôle | Stockage |
|---|---|---|---|
| discovery-service | 8761 | Annuaire Eureka | – |
| gateway-service | 8080 | Point d'entrée unique, validation JWT, règles d'accès par rôle, propagation de l'identité (`X-User-*`) | – |
| auth-service | 8081 | Inscription, connexion, émission des JWT | H2 (JPA) |
| book-service | 8082 | Catalogue réactif : CRUD, recherche, réservation atomique d'exemplaires, flux SSE | H2 (R2DBC) |
| loan-service | 8083 | Emprunts et retours, règles métier, détection des retards (tâche planifiée) | H2 (JPA) |
| notification-service | 8084 | Consomme les événements Kafka, envoie les e-mails, historise les notifications | H2 (JPA) |

### Flux « emprunter un livre »

1. `POST /api/loans {"bookId":5}` arrive à la **gateway**. Elle valide le JWT, supprime les en-têtes `X-User-*` envoyés par le client, puis ajoute `X-User-Name`, `X-User-Email` et `X-User-Roles` à partir du jeton.
2. **loan-service** vérifie les règles métier : 3 emprunts actifs au maximum par utilisateur, et pas deux fois le même livre.
3. **loan-service** appelle **book-service** de façon synchrone (`RestClient` load-balancé, résolu par Eureka). L'appel `PUT /api/books/5/reserve` fait un `UPDATE … WHERE available_copies > 0`, ce qui est atomique et empêche le surbooking. S'il ne reste aucun exemplaire, book-service renvoie **409**.
4. L'emprunt est enregistré. Si cette écriture échoue, une **compensation** appelle `release` pour remettre l'exemplaire en stock.
5. **Après le commit** (`@TransactionalEventListener(AFTER_COMMIT)`), l'événement `LOAN_CREATED` est publié sur Kafka.
6. **notification-service** consomme l'événement. Le traitement est idempotent grâce à l'`eventId`. Il envoie ensuite l'e-mail (visible dans Mailpit) et enregistre la notification.

### Flux « rendre un livre »

`PUT /api/loans/{id}/return` → l'emprunt passe à l'état RETURNED → après le commit :
- **RabbitMQ** reçoit `BookReturnedMessage` : book-service remet l'exemplaire en stock (avec retry ×3).
- **Kafka** reçoit `LOAN_RETURNED` : une notification de confirmation est envoyée.

### Pourquoi Kafka **et** RabbitMQ ?

- **Kafka** porte un *flux d'événements métier* (ce qui s'est passé). Il est rejouable, partitionné par utilisateur pour garder l'ordre des événements, et d'autres consommateurs pourront s'y abonner plus tard (statistiques, recommandations…).
- **RabbitMQ** porte une *commande ciblée* (« remets cet exemplaire en stock ») vers un seul destinataire, avec accusé de réception et retry. C'est le cas d'usage typique d'une file de messages.

---

## 3. Sécurité (JWT)

- `auth-service` signe les jetons en **HS256** avec un secret partagé (`JWT_SECRET`, 32 caractères minimum). Claims : `sub`, `email`, `roles`, `iss` et `exp` (1 h).
- La gateway valide la signature et l'expiration (`NimbusReactiveJwtDecoder`) et convertit le claim `roles` en `ROLE_*`.
- Règles d'accès dans la gateway :

| Ressource | Accès |
|---|---|
| `/auth/**` | public |
| `GET /api/books/**` | utilisateur authentifié |
| `POST/PUT/DELETE /api/books/**` | `ADMIN` |
| `/api/books/*/reserve`, `/api/books/*/release` | **interdit depuis l'extérieur** (appel interne uniquement) |
| `GET /api/loans`, `GET /api/notifications` | `ADMIN` |
| le reste | utilisateur authentifié |

- Comptes de démonstration : **admin / admin123** (ADMIN) et **user / user123** (USER).

> Dans Docker Compose, seule la gateway (8080) est exposée : les microservices ne sont joignables que par le réseau interne. C'est ce qui rend fiable la propagation de l'identité par en-têtes.

---

## 4. Test de contrat (Spring Cloud Contract)

**Producteur : `book-service`**
- `src/test/resources/contracts/books/*.groovy` contient 4 contrats : livre trouvé, livre inconnu (404), réservation réussie, réservation refusée (409).
- Au build, le plugin `spring-cloud-contract-maven-plugin` :
  1. **génère des tests JUnit 5** (mode `WEBTESTCLIENT`) qui s'appuient sur `BookContractBase` et vérifient que le contrôleur WebFlux respecte chaque contrat ;
  2. **produit le jar `book-service-stubs`**, qui contient les mappings WireMock.

**Consommateur : `loan-service`**
- `BookClientContractTest` démarre les stubs avec `StubRunnerExtension` (mode `CLASSPATH`) et vérifie que le vrai `BookClient` interprète correctement chaque réponse : désérialisation, 404 → `BookNotFoundException`, 409 → `BookUnavailableException`.

Si l'un des deux côtés casse le contrat, le build échoue.

```bash
mvn clean install                          # génère + exécute les tests producteur puis consommateur
ls book-service/target/generated-test-sources/contracts   # tests générés
```

---

## 5. Lancer le projet

### Prérequis
JDK 17 ou plus, Maven 3.9 ou plus, Docker.

### Option A : tout dans Docker
```bash
mvn clean install
docker compose up --build
```

### Option B : infrastructure dans Docker, services dans l'IDE
```bash
docker compose up -d rabbitmq kafka mailpit
mvn clean install
# puis démarrer dans cet ordre (IDE ou terminal) :
java -jar discovery-service/target/discovery-service.jar
java -jar auth-service/target/auth-service.jar
java -jar book-service/target/book-service.jar
java -jar loan-service/target/loan-service.jar
java -jar notification-service/target/notification-service.jar --app.mail.enabled=true
java -jar gateway-service/target/gateway-service.jar
```

> `mvn install` (ou au minimum `package`) est nécessaire : le jar de stubs de book-service doit exister pour exécuter le test de contrat de loan-service. `mvn test` seul échouerait sur cette dépendance.

### Interfaces utiles
| URL | Contenu |
|---|---|
| http://localhost:8761 | Tableau de bord Eureka (les 5 services doivent apparaître) |
| http://localhost:15672 | Console RabbitMQ (guest/guest) |
| http://localhost:8025 | Mailpit : e-mails de notification reçus |

---

## 6. Scénario de démonstration

### Avec Postman (recommandé)

1. **Import** → `Bibliotheque.postman_collection.json` (à la racine du dépôt).
2. Exécuter les dossiers dans l'ordre. Les jetons JWT et l'id de l'emprunt sont enregistrés automatiquement.
3. Pour tout lancer d'un coup : **⋯ → Run collection**.

| # | Requête | Attendu | Effet |
|---|---|---|---|
| 1-2 | Login admin / Login user | 200 + `accessToken` | Jetons enregistrés |
| 3 | Lister les livres | 200 (5 livres) | – |
| 4 | Ajouter un livre (ADMIN) | 201 | 6 livres |
| 5 | Ajouter un livre (USER) | 403 | Refusé (rôle) |
| 6 | Emprunter le livre 5 | 201 | Stock 0, **e-mail via Kafka** |
| 7 | Livre 5 par admin | 409 | Plus d'exemplaire |
| 8 | Rendre le livre | 200 | **RabbitMQ** → stock 1, 2e e-mail |
| 9 | Mes notifications | 200 (2 notifications) | – |
| 10 | Sans jeton / endpoint interne | 401 / 403 | Sécurité |

> Pour rejouer le scénario depuis l'état initial : `docker compose down` puis `docker compose up` (les bases H2 sont en mémoire).

### Avec curl

Le fichier `requests.http` contient le même scénario pour IntelliJ ou pour VS Code (extension REST Client).

```bash
# Connexion
USER_TOKEN=$(curl -s -X POST localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"user","password":"user123"}' | jq -r .accessToken)
ADMIN_TOKEN=$(curl -s -X POST localhost:8080/auth/login -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}' | jq -r .accessToken)

# Catalogue (WebFlux)
curl -s localhost:8080/api/books -H "Authorization: Bearer $USER_TOKEN" | jq

# Dans un autre terminal : suivre la disponibilité en temps réel (SSE)
curl -N localhost:8080/api/books/stream -H "Authorization: Bearer $USER_TOKEN"

# Emprunter le livre 5 (un seul exemplaire)
curl -s -X POST localhost:8080/api/loans -H "Authorization: Bearer $USER_TOKEN" \
  -H 'Content-Type: application/json' -d '{"bookId":5}' | jq
# -> 201, l'événement apparaît dans le flux SSE, un e-mail arrive dans Mailpit

# L'admin tente d'emprunter le même livre -> 409 BOOK_UNAVAILABLE
curl -s -X POST localhost:8080/api/loans -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H 'Content-Type: application/json' -d '{"bookId":5}' | jq

# Retour (remplacer 1 par l'id de l'emprunt)
curl -s -X PUT localhost:8080/api/loans/1/return -H "Authorization: Bearer $USER_TOKEN" | jq
# -> RabbitMQ remet l'exemplaire en stock, Kafka déclenche la notification de retour

curl -s localhost:8080/api/notifications/me -H "Authorization: Bearer $USER_TOKEN" | jq
```

Cas d'erreur à montrer : requête sans jeton → 401 ; `POST /api/books` avec le rôle USER → 403 ; `PUT /api/books/1/reserve` depuis l'extérieur → 403 ; 4e emprunt simultané → 422.

---

## 7. Structure

```
library-microservices/
├── pom.xml                      # parent : versions Boot / Cloud / Contract
├── docker-compose.yml           # RabbitMQ, Kafka (KRaft), Mailpit + 6 services
├── requests.http                # scénario de démo (IntelliJ / VS Code)
├── Bibliotheque.postman_collection.json  # scénario de démo Postman
├── discovery-service/           # Eureka Server
├── gateway-service/             # Gateway + sécurité JWT + filtre X-User-*
├── auth-service/                # users, BCrypt, émission JWT
├── book-service/                # WebFlux, R2DBC, RabbitMQ listener, SSE, contrats (producteur)
├── loan-service/                # emprunts, RestClient lb, Kafka + RabbitMQ producer, contrat (consommateur)
└── notification-service/        # Kafka consumer, e-mail, idempotence
```

## 8. Pistes d'amélioration

- **Pattern Outbox** : il garantirait la publication d'un événement même en cas de panne entre le commit et l'envoi.
- **Resilience4j** (circuit breaker + retry) sur l'appel loan → book.
- **Config Server** pour centraliser les fichiers `application.yml`.
- **Clés RSA** (RS256 + endpoint JWKS) à la place du secret partagé.
- **PostgreSQL** à la place de H2, et Testcontainers pour les tests d'intégration Kafka et RabbitMQ.
- **Recommandations** : « les lecteurs qui ont emprunté ce livre ont aussi emprunté… », calculées à partir du flux Kafka.

## 👥 Auteur


- **SELMANI Majdouline** : [@compte-github](https://github.com/Majdoulines)

Encadré par : **Nom du professeur**