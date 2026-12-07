# AffiliateLink — Plateforme d'affiliation sécurisée

API REST modulaire (Java 17 · Spring Boot 4 · Spring Security 7 · PostgreSQL) qui met en relation des **advertisers** (marques) et des **publishers** (créateurs de contenu).

Ce dépôt contient la version **sécurisée** de l'API : authentification JWT, renouvellement de session, autorisation par rôle et par propriété des données.

> Projet réalisé dans le cadre du brief **« AffiliateLink : sécuriser l'API avec Spring Security »** — JavaTwin 2026/2027.

---

## 📌 Sommaire

1. [Contexte](#-contexte)
2. [Stack technique](#️-stack-technique)
3. [Architecture](#️-architecture)
4. [Choix de sécurité](#-choix-de-sécurité)
5. [Chaîne de filtres](#-chaîne-de-filtres)
6. [Diagramme de classes](#-diagramme-de-classes)
7. [Installation et lancement](#-installation-et-lancement)
8. [Utiliser l'API](#-utiliser-lapi)
9. [Format des erreurs](#-format-des-erreurs)
10. [Tests](#-tests)
11. [Documentation consultée](#-documentation-consultée)
12. [Organisation Git](#-organisation-git)

---

## 🎯 Contexte

Avant la sécurisation, l'API était ouverte à tous :

- un testeur a publié une campagne **au nom d'une autre marque** en changeant simplement un identifiant dans la requête ;
- **n'importe qui** pouvait suspendre un compte.

Demandes du CTO avant la bêta :

| Besoin | Solution mise en place |
|---|---|
| Chaque utilisateur s'authentifie | Inscription + connexion, mots de passe hachés (BCrypt), **JWT** |
| Chacun n'accède qu'à ce que son rôle permet | Règles `requestMatchers` par rôle : `ADVERTISER`, `PUBLISHER`, `ADMIN` |
| Un advertiser ne touche qu'à ses propres offres | `advertiserId` lu **dans le token**, jamais dans le body + contrôle de propriété → `403` |
| Une connexion expire rapidement | **Access token de 15 minutes** |
| Pas besoin de retaper le mot de passe | **Refresh token de 7 jours**, renouvelé automatiquement (rotation) |

---

## 🛠️ Stack technique

- **Java 17**, **Spring Boot 4.1**
- **Spring Security 7** + **OAuth2 Resource Server** (JWT via Nimbus)
- Spring Web MVC, Spring Data JPA, Bean Validation
- **Spring Modulith** (architecture en modules)
- **PostgreSQL 17** + **Flyway**
- Lombok, Maven, Docker Compose
- JUnit 5, Mockito, MockMvc, Testcontainers, JaCoCo

---

## 🏗️ Architecture

Monolithe modulaire (Spring Modulith) : chaque module expose une API publique dans son package racine, le reste est interne.

```text
ma.youcode.affiliatelink
├── shared        → exceptions + GlobalExceptionHandler (module ouvert)
├── profile       → advertisers, publishers, statut des profils
│   └── ProfileApi (API publique : création de profil, statut actif)
├── offer         → offres, tags, campagnes
└── security      → authentification, tokens, autorisation
    ├── CurrentUser           (API publique : utilisateur connecté)
    ├── config                (SecurityConfig, JwtConfig, AdminSeeder)
    ├── controller            (AuthController)
    ├── dto
    ├── entity                (UserAccount, RefreshToken)
    ├── enums                 (Role)
    ├── repository
    └── service               (AuthService, JwtService, RefreshTokenService, UserAccountDetailsService)
```

Dépendances entre modules :

```text
security ──► profile (ProfileApi)      security ──► shared
offer    ──► security (CurrentUser)    offer    ──► profile (AdvertiserApi)
```

`security` ne lit jamais les tables de `profile` : il passe par `ProfileApi`. `ModularityTest` vérifie ces règles.

---

## 🔐 Choix de sécurité

### 1. Authentification par JWT (OAuth2 Resource Server)

- L'API est un **resource server** : elle accepte des JWT dans le header `Authorization: Bearer <token>`.
- Les tokens sont **signés en HS256** avec une clé symétrique issue de la variable d'environnement `JWT_SECRET` (≥ 256 bits).
    - `NimbusJwtEncoder` **signe** les tokens (login, refresh).
    - `NimbusJwtDecoder` **vérifie** la signature et l'expiration à chaque requête.
- Contenu du token : `sub` (id du compte), `role`, `profileId`, `iat`, `exp`. **Aucune donnée personnelle** (pas d'email) — loi 09-08.
- Pas de serveur d'autorisation externe (Google, Keycloak…) : l'application délivre elle-même ses tokens, car le brief impose une inscription avec mot de passe haché et un refresh token révocable.

### 2. Deux tokens

| | Access token | Refresh token |
|---|---|---|
| Format | JWT signé HS256 | Chaîne opaque (UUID) |
| Durée | **15 minutes** | **7 jours** |
| Stockage | Côté client uniquement (stateless) | **En base** (`security_refresh_tokens`) |
| Transport | Header `Authorization: Bearer …` | Body JSON de `/refresh` et `/logout` |
| Révocable | Non (expire vite) | **Oui** (logout, rotation) |

**Rotation** : à chaque `/refresh`, l'ancien refresh token est révoqué et un nouveau est délivré. Un refresh token ne sert qu'une fois ; réutilisé → `401`.

**Compromis assumé** : un compte suspendu garde son access token jusqu'à son expiration (15 min max), mais **ne peut plus le renouveler**.

### 3. Mots de passe

- Hachés avec **BCrypt** (`BCryptPasswordEncoder`) : jamais stockés ni renvoyés en clair.
- Les DTO de réponse ne contiennent jamais de mot de passe.
- Message d'erreur identique que l'email existe ou non (`Bad credentials`) : pas d'énumération des comptes.

### 4. Composants Spring Security utilisés

Un seul `AuthenticationManager` (`ProviderManager`) avec **deux `AuthenticationProvider`** :

| Provider | Utilisé pour | Reçoit | S'appuie sur |
|---|---|---|---|
| `DaoAuthenticationProvider` | **Login** | `UsernamePasswordAuthenticationToken(email, password)` | `UserAccountDetailsService` → `UserDetails` (`User`) + `PasswordEncoder` |
| `JwtAuthenticationProvider` | **Chaque requête protégée** | `BearerTokenAuthenticationToken` | `JwtDecoder` + converter `Jwt → CurrentUser` |

Le résultat (`Authentication` contenant un `CurrentUser` et l'autorité `ROLE_xxx`) est placé dans le **`SecurityContextHolder`**, puis récupéré dans les contrôleurs avec `@AuthenticationPrincipal CurrentUser user`.

Un compte `PENDING` ou `SUSPENDED` est marqué `disabled` dans `UserDetails` → **aucun token n'est délivré**.

### 5. Autorisation par rôle (`requestMatchers`)

Règles lues **de haut en bas**, la première qui correspond s'applique :

```java
.requestMatchers("/error").permitAll()
.requestMatchers("/api/auth/**").permitAll()
.requestMatchers("/api/admin/**").hasRole("ADMIN")
.requestMatchers(HttpMethod.POST, "/api/advertisers", "/api/publishers").hasRole("ADMIN")
.requestMatchers(HttpMethod.POST, "/api/offres/**").hasRole("ADVERTISER")
.requestMatchers(HttpMethod.PUT, "/api/offres/**").hasRole("ADVERTISER")
.requestMatchers(HttpMethod.PATCH, "/api/campaigns/**").hasRole("ADVERTISER")
.requestMatchers(HttpMethod.POST, "/api/tags").hasAnyRole("ADVERTISER", "ADMIN")
.anyRequest().authenticated()
```

- Aucune route d'inscription ne permet de choisir le rôle : **impossible de s'inscrire en ADMIN**.
- Le compte ADMIN est créé au démarrage par `AdminSeeder` à partir de `ADMIN_EMAIL` / `ADMIN_PASSWORD`.

### 6. Autorisation par propriété des données

Le rôle ne suffit pas : un advertiser a le droit de gérer **des** offres, mais seulement **les siennes**.

- À la création, l'`advertiserId` est pris dans le token (`user.profileId()`), **jamais dans le body** (le champ a été supprimé de `OfferReqDto`) → corrige le bug constaté en staging.
- À la modification d'une offre ou d'une campagne, le service compare le propriétaire avec l'utilisateur connecté ; sinon `AccessDeniedException` → **`403`**.
- Le propriétaire d'une offre ne change jamais lors d'une mise à jour.

### 7. Secrets et données personnelles

- **Aucun secret dans le dépôt** : `JWT_SECRET`, `ADMIN_PASSWORD`, identifiants de base sont lus depuis l'environnement (`.env`, ignoré par Git). Un modèle est fourni dans `.env.example`.
- Aucun email, mot de passe ni token n'est écrit dans les logs.
- CSRF désactivé : pas de cookie de session (API stateless, token dans un header).

---

## 🔗 Chaîne de filtres

```mermaid
flowchart TD
    A[Requête HTTP] --> B[DelegatingFilterProxy → FilterChainProxy]
    B --> C[SecurityContextHolderFilter]
    C --> D[HeaderWriterFilter]
    D --> E[LogoutFilter]
    E --> F["⭐ BearerTokenAuthenticationFilter<br/>(filtre JWT — OAuth2 Resource Server)"]
    F -->|token invalide / expiré| X401["AuthenticationEntryPoint → 401"]
    F -->|pas de token ou token valide| G[RequestCacheAwareFilter<br/>SecurityContextHolderAwareRequestFilter]
    G --> H[AnonymousAuthenticationFilter]
    H --> I[ExceptionTranslationFilter]
    I --> J["AuthorizationFilter<br/>(requestMatchers)"]
    J -->|règle OK| K[DispatcherServlet → Controller]
    J -->|utilisateur anonyme| X401b["AuthenticationEntryPoint → 401"]
    J -->|connecté mais rôle insuffisant| X403["AccessDeniedHandler → 403"]
    K -->|AccessDeniedException du service<br/>offre d'un autre advertiser| X403b["GlobalExceptionHandler → 403"]
```

### Requête autorisée — `POST /api/offres` avec un token ADVERTISER valide

1. `BearerTokenAuthenticationFilter` lit `Authorization: Bearer …` et crée un `BearerTokenAuthenticationToken`.
2. L'`AuthenticationManager` le confie au `JwtAuthenticationProvider`, qui vérifie le token avec le `JwtDecoder` (signature HS256 + `exp`).
3. Le converter transforme le `Jwt` en `CurrentUser` + `ROLE_ADVERTISER`, placé dans le `SecurityContextHolder`.
4. `AuthorizationFilter` trouve la règle `POST /api/offres/** → hasRole("ADVERTISER")` : accès autorisé.
5. Le contrôleur reçoit `@AuthenticationPrincipal CurrentUser user` et crée l'offre avec `user.profileId()` → `201`.

### Requête refusée

| Cas | Où c'est bloqué | Réponse |
|---|---|---|
| Pas de header `Authorization` | `AuthorizationFilter` (utilisateur anonyme) → `ExceptionTranslationFilter` → `AuthenticationEntryPoint` | **401** |
| Token expiré, mal signé, malformé | `BearerTokenAuthenticationFilter` → `AuthenticationEntryPoint` | **401** |
| PUBLISHER sur `POST /api/offres` | `AuthorizationFilter` (connecté, mauvais rôle) → `AccessDeniedHandler` | **403** |
| ADVERTISER sur l'offre d'un autre | Service → `AccessDeniedException` → `GlobalExceptionHandler` | **403** |

### 401 ou 403 ?

- **401 Unauthorized** : *« je ne sais pas qui vous êtes »* — authentification absente ou invalide.
- **403 Forbidden** : *« je sais qui vous êtes, mais vous n'avez pas le droit »* — rôle ou propriété insuffisants.

> La liste exacte des filtres s'affiche au démarrage avec `logging.level.org.springframework.security=DEBUG` (ligne `Will secure any request with [...]`).

---

## 🧩 Diagramme de classes

```mermaid
classDiagram
    direction LR

    class UserAccount {
        -Long id
        -String email
        -String password  // hash BCrypt
        -Role role
        -Long profileId
    }

    class RefreshToken {
        -Long id
        -String token
        -Instant expiresAt
        -boolean revoked
    }

    class Role {
        <<enumeration>>
        ADVERTISER
        PUBLISHER
        ADMIN
    }

    class CurrentUser {
        <<record>>
        Long accountId
        Long profileId
        String role
    }

    class Profile {
        <<abstract>>
        -Long id
        -String email
        -ProfileStatue status
    }
    class Advertiser
    class Publisher
    class Offer {
        -Long id
        -Long advertiserId
        -String title
    }
    class Campaign

    RefreshToken "*" --> "1" UserAccount
    UserAccount --> Role
    UserAccount ..> Profile
    Profile <|-- Advertiser
    Profile <|-- Publisher
    Advertiser "1" <.. "*" Offer 
    Offer "1" --> "*" Campaign
    CurrentUser ..> UserAccount 
```

- `UserAccount` (module `security`) contient uniquement les informations de connexion ; les informations métier restent dans `Profile` (module `profile`).
- Le lien se fait par `profileId`, sans clé étrangère JPA entre modules (Spring Modulith).
- L'ADMIN n'a pas de profil (`profileId = null`).

---

## 🚀 Installation et lancement

### Prérequis

- JDK 17, Maven, Docker Desktop, Git

### 1. Cloner

```bash
git clone https://github.com/mouadziyani/affiliatelink.git
cd affiliatelink
```

### 2. Variables d'environnement

Copier `.env.example` en `.env` et compléter :

```env
POSTGRES_USER=
DB_PASSWORD=
JWT_SECRET=          # ≥ 32 caractères, ex : head -c 48 /dev/urandom | base64
ADMIN_EMAIL=
ADMIN_PASSWORD=
```

> `.env` est ignoré par Git. Ne jamais committer de secret.

### 3. Base de données

```bash
docker compose up -d
```

Flyway applique automatiquement les migrations (dont `V5__create_security_tables.sql`).

### 4. Application

```bash
./mvnw spring-boot:run        # Windows : mvnw.cmd spring-boot:run
```

Au premier démarrage, `AdminSeeder` crée le compte ADMIN.

---

<<<<<<< Updated upstream
Developed by **Mouad Ziyani**  
Sprint 3 — Brief 2
=======
## 📡 Utiliser l'API

### Endpoints d'authentification (publics)

| Méthode | Route | Description | Réponse |
|---|---|---|---|
| POST | `/api/auth/register/advertiser` | Inscription advertiser (statut `PENDING`) | `201` · `400` · `409` |
| POST | `/api/auth/register/publisher` | Inscription publisher (statut `PENDING`) | `201` · `400` · `409` |
| POST | `/api/auth/login` | Connexion → access + refresh token | `200` · `401` |
| POST | `/api/auth/refresh` | Nouveau couple de tokens | `200` · `401` |
| POST | `/api/auth/logout` | Révoque le refresh token | `204` |

### Accès aux routes métier

| Méthode | Route | Accès |
|---|---|---|
| GET | `/api/admin/profiles` | ADMIN |
| PATCH | `/api/admin/profiles/{id}/status` | ADMIN |
| POST | `/api/advertisers`, `/api/publishers` | ADMIN |
| POST | `/api/offres` | ADVERTISER (l'offre lui appartient) |
| PUT | `/api/offres/{id}` | ADVERTISER **propriétaire** |
| POST | `/api/offres/{id}/campaigns` | ADVERTISER **propriétaire** |
| PATCH | `/api/campaigns/{id}/status` | ADVERTISER **propriétaire** |
| POST | `/api/tags` | ADVERTISER, ADMIN |
| GET | `/api/offres`, `/api/campaigns`, `/api/tags`, `/api/advertisers`, `/api/publishers` | Tout utilisateur connecté |

### Scénario complet

```bash
# 1. Inscription d'un advertiser → 201 (compte PENDING)
curl -X POST http://localhost:8080/api/auth/register/advertiser \
  -H "Content-Type: application/json" \
  -d '{"email":"brand@acme.ma","password":"password123","companyName":"Acme","sector":"tech","website":"https://acme.ma"}'

# 2. Connexion admin → récupérer accessToken (ADMIN_TOKEN)
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"<ADMIN_EMAIL>","password":"<ADMIN_PASSWORD>"}'

# 3. L'admin active le profil
curl -X PATCH http://localhost:8080/api/admin/profiles/1/status \
  -H "Authorization: Bearer <ADMIN_TOKEN>" -H "Content-Type: application/json" \
  -d '{"statue":"ACTIVE"}'

# 4. Connexion advertiser → accessToken (ADV_TOKEN) + refreshToken
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"brand@acme.ma","password":"password123"}'

# 5. Créer une offre (pas d'advertiserId dans le body) → 201
curl -X POST http://localhost:8080/api/offres \
  -H "Authorization: Bearer <ADV_TOKEN>" -H "Content-Type: application/json" \
  -d '{"title":"Laptop Pro","description":"Super laptop","landingUrl":"https://acme.ma/laptop","offerNiche":"TECH","tags":["tech"]}'

# 6. Renouveler la session → nouveaux tokens (l'ancien refresh token devient invalide)
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" -d '{"refreshToken":"<REFRESH_TOKEN>"}'

# 7. Déconnexion → 204
curl -X POST http://localhost:8080/api/auth/logout \
  -H "Content-Type: application/json" -d '{"refreshToken":"<REFRESH_TOKEN>"}'
```

Réponse de `/login` et `/refresh` :

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "refreshToken": "3f9c1b2e-8a7d-4c1e-9b0a-...",
  "tokenType": "Bearer"
}
```

---

## ❗ Format des erreurs

Toutes les erreurs, **y compris 401 et 403**, utilisent le même format `ProblemDetail` (RFC 9457) via `GlobalExceptionHandler`.
L'`AuthenticationEntryPoint` et l'`AccessDeniedHandler` délèguent au `HandlerExceptionResolver` de Spring MVC, ce qui permet au `@RestControllerAdvice` de traiter aussi les erreurs levées dans les filtres.

```json
{
  "type": "about:blank",
  "title": "Unauthorized",
  "status": 401,
  "detail": "Bad credentials",
  "instance": "/api/auth/login"
}
```

| Statut | Cas |
|---|---|
| 400 | Données invalides (email mal formé, mot de passe < 8 caractères…) |
| 401 | Pas de token, token invalide/expiré, mauvais identifiants, compte inactif, refresh token expiré/révoqué |
| 403 | Rôle insuffisant, ressource d'un autre advertiser |
| 404 | Ressource introuvable |
| 409 | Email déjà utilisé, conflit métier |

---

## 🧪 Tests

```bash
./mvnw verify
```

| Test | Ce qui est vérifié |
|---|---|
| `AuthServiceTest` | Inscription (mot de passe haché, email déjà utilisé → 409), connexion (identifiants valides, invalides, compte inactif → pas de token) |
| `JwtServiceTest` | Génération du token, rejet d'un token expiré, mal signé ou malformé |
| `RefreshTokenServiceTest` | Refresh token valide, expiré, révoqué, inconnu ; logout sans erreur |
| `SecurityRulesTest` | Règles par rôle : sans token → 401, mauvais rôle → 403, bon rôle → 2xx, format d'erreur standard |
| `OfferServicesTest` | Modifier l'offre d'un autre advertiser → `AccessDeniedException` (403) |
| `ModularityTest` | Respect des frontières Spring Modulith |

Couverture mesurée avec JaCoCo (seuil : 60 % des lignes).

---

## 📚 Documentation consultée

| Choix | Source |
|---|---|
| Architecture des filtres, `FilterChainProxy`, `ExceptionTranslationFilter` | [Spring Security — Architecture](https://docs.spring.io/spring-security/reference/servlet/architecture.html) |
| `requestMatchers`, `hasRole` | [Authorize HttpServletRequests](https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html) |
| `AuthenticationManager`, `ProviderManager`, `AuthenticationProvider`, `SecurityContextHolder` | [Servlet Authentication Architecture](https://docs.spring.io/spring-security/reference/servlet/authentication/architecture.html) |
| `UserDetailsService`, `DaoAuthenticationProvider` | [DaoAuthenticationProvider](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/dao-authentication-provider.html) |
| BCrypt | [Password Storage](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html) |
| JWT, `JwtDecoder`, clé symétrique | [OAuth2 Resource Server — JWT](https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html) |
| Tests MockMvc avec sécurité | [Spring Security — Testing with MockMvc](https://docs.spring.io/spring-security/reference/servlet/test/mockmvc/index.html) |
| Bonnes pratiques JWT | [OWASP — JSON Web Token Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_for_Java_Cheat_Sheet.html) |
| Modules | [Spring Modulith](https://docs.spring.io/spring-modulith/reference/) |
| Renommage des starters en Spring Boot 4 | [OpenRewrite — Boot 4 starters](https://docs.openrewrite.org/recipes/java/spring/boot4/renamedeprecatedstartersmanagedversions) |

---

## 🌿 Organisation Git

- `main` — version stable · `develop` — intégration
- Une branche et une pull request par user story :

| Jira | Branche | User story |
|---|---|---|
| KAN-7 | `feature/US1-inscription` | Inscription |
| KAN-8 | `feature/US2-connexion` | Connexion |
| KAN-9 | `feature/US3-filtre-jwt` | Accès aux routes protégées (filtre JWT) |
| KAN-10 | `feature/US4-refresh-token` | Renouvellement de la session |
| KAN-11 | `feature/US5-deconnexion` | Déconnexion |
| KAN-12 | `feature/US6-roles` | Accès selon le rôle |
| KAN-13 | `feature/US7-propriete-offres` | Propriété des offres |
| KAN-14 | `feature/US8-erreurs-securite` | Erreurs de sécurité uniformes |

Chaque pull request cite la documentation consultée pour le choix de sécurité concerné.

---

## 👤 Auteur

**Mouad Ziyani** — Développeur Full-Stack (PHP/Laravel · Java/Spring · React)

[![Portfolio](https://img.shields.io/badge/Portfolio-mouadziyani.com-d92632?style=flat-square)](https://mouadziyani.com)
[![LinkedIn](https://img.shields.io/badge/LinkedIn-Mouad%20Ziyani-0A66C2?style=flat-square&logo=linkedin)](https://www.linkedin.com/in/mouad-ziyani-956484339)
[![GitHub](https://img.shields.io/badge/GitHub-mouadziyani-181717?style=flat-square&logo=github)](https://github.com/mouadziyani)

## 📄 Licence

© 2025-2026 Mouad Ziyani — **Tous droits réservés.**

Ce projet est publié uniquement à titre de démonstration (portfolio). Il est **interdit** de copier, cloner, modifier, redistribuer ou réutiliser ce code, en tout ou en partie, sans l'autorisation écrite préalable de l'auteur. Voir le fichier [LICENSE](LICENSE).
>>>>>>> Stashed changes
