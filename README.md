# Activité Pratique N°5 – Sécurité des systèmes distribués : OAuth2, OIDC, Keycloak

**Auteure : Salma BALMIR** – 2ème année Master SDIA – ENSET Mohammedia
**Module :** Systèmes distribués – **Année universitaire :** 2026/2027

## Sécuriser une architecture micro-services Spring / Angular avec Keycloak

Deux micro-services Spring Boot (**Inventory Service** et **Order Service**) et un frontend **Angular** sont
protégés par **Keycloak** (OAuth2 / OpenID Connect). Le frontend obtient un jeton JWT auprès de Keycloak, l'envoie
au micro-service Order, qui le **renvoie** à Inventory avec OpenFeign.

```mermaid
flowchart LR
    U([Navigateur]) -->|Authorization Code + PKCE| KC[Keycloak :8180<br/>realm bdcc-realm]
    U --> FE[Angular :4200]
    FE -->|Bearer JWT| ORD[Order Service :8088<br/>H2 orders-db]
    FE -->|Bearer JWT| INV[Inventory Service :8087<br/>H2 products-db]
    ORD -->|OpenFeign + même JWT| INV
    ORD -. clé publique JWK .-> KC
    INV -. clé publique JWK .-> KC
```

| Brique | Technologie |
|---|---|
| Serveur d'identité | Keycloak 26.0.7 (Docker), realm `bdcc-realm`, rôles `USER` et `ADMIN` |
| Micro-services | Spring Boot 3.4.4, Java 21, Spring Data JPA, H2, Lombok |
| Sécurité back-end | Spring Security, serveur de ressources OAuth2 (JWT), `@PreAuthorize` |
| Communication inter-services | Spring Cloud OpenFeign avec propagation du JWT |
| Frontend | Angular 19, Bootstrap 5, `keycloak-angular` / `keycloak-js` |

> **Port de Keycloak : 8180.** Le port 8080 de ma machine est déjà occupé par un autre service, Keycloak est donc
> publié sur `8180` (`8180:8080`). Toutes les URL de ce dépôt utilisent ce port.

---

## 1. Installation et configuration de Keycloak avec Docker

Pour éviter d'installer Keycloak en local, on utilise son image Docker officielle, en mode développement
(`start-dev`), avec un compte administrateur créé au démarrage et un volume qui conserve la configuration :

```bash
docker compose up -d          # lance Keycloak (docker-compose.yml)
python keycloak/enable-service-account.py
```

La console d'administration est accessible sur <http://localhost:8180> (`admin` / `admin`).

Le realm est importé automatiquement depuis [`keycloak/bdcc-realm.json`](keycloak/bdcc-realm.json) :

- un **realm** `bdcc-realm` (il isole les utilisateurs, les clients et les rôles) ;
- deux **rôles** : `USER` et `ADMIN` ;
- le client **`ecom-client`** (confidentiel, secret `ecom-client-secret`) avec *Standard flow*, *Direct access grants*
  et *Service accounts roles* : il sert aux tests avec `curl` ;
- le client **`ecom-client-ang`** (public, PKCE S256) pour l'application Angular ;
- deux **utilisateurs** (mot de passe `1234`, non temporaire) : `user1` (rôle `USER`) et `admin1` (rôles `USER` et
  `ADMIN`).

Keycloak 26.0.7 ne sait pas créer le compte de service pendant l'import du realm (`Session not bound to a realm`) :
le script `keycloak/enable-service-account.py` l'active donc par l'API d'administration après le démarrage.

| Clients | Rôles | Utilisateurs |
|---|---|---|
| ![Clients](docs/images/kc-clients.png) | ![Rôles](docs/images/kc-roles.png) | ![Utilisateurs](docs/images/kc-users.png) |

![Paramètres du client ecom-client](docs/images/kc-client-settings.png)

### Test de l'authentification et analyse des JWT

Trois grants sont testés (`python keycloak/test-grants.py`, équivalent des commandes `curl`) : **password**,
**refresh token** et **client credentials**. Les JWT (Access Token et Refresh Token) sont décodés : utilisateur,
rôles (`realm_access.roles`), client (`azp`) et durées de validité.

```bash
curl -X POST http://localhost:8180/realms/bdcc-realm/protocol/openid-connect/token \
  -d grant_type=password -d client_id=ecom-client -d client_secret=ecom-client-secret \
  -d username=user1 -d password=1234
```

![Grants Keycloak](docs/images/test-grants.png)

---

## 2. Création du micro-service Inventory Service

- `entities` : l'entité `Product` (`id`, `name`, `price`, `quantity`) ;
- `repository` : l'interface `ProductRepository` (Spring Data JPA) ;
- `web` : `ProductRestController`, avec une méthode qui retourne la liste des produits et une autre qui retourne un
  produit par son identifiant ;
- données de test : trois produits (P01 Computer, P02 Printer, P03 Smartphone) insérés avec un `CommandLineRunner`
  dans la base H2 `products-db` (port **8087**).

### Configuration de la sécurité

- dépendance `spring-boot-starter-oauth2-resource-server` ;
- dans `application.properties` : l'`issuer-uri` du realm et l'adresse des clés publiques (`jwk-set-uri`) ;
- classe `SecurityConfig` (`@Configuration`, `@EnableWebSecurity`) avec un `SecurityFilterChain` : sessions
  `STATELESS`, CSRF désactivé, **toutes les requêtes authentifiées** sauf la console H2 ;
- **CORS** : un bean `CorsConfigurationSource` qui autorise l'origine du frontend (`http://localhost:4200`) et qui
  fonctionne aussi pour les routes protégées, à la place de `@CrossOrigin`.

Sans jeton, l'accès est refusé (`401`) ; avec un jeton émis par Keycloak, il est autorisé.

### Sécurité du back-end par rôle

- `JWTAuthConverter` : convertit le JWT en authentification Spring Security. Les rôles du realm
  (`realm_access.roles`) deviennent des **autorités** ;
- `@EnableMethodSecurity` dans `SecurityConfig` et `@PreAuthorize` dans le contrôleur :
  - `GET /api/products` : `hasAuthority('ADMIN')` ;
  - `GET /api/products/{id}` : `hasAuthority('USER')` ;
- `GET /api/auth` renvoie l'authentification courante (utile pour vérifier un jeton).

---

## 3. Création du frontend Angular

- création de l'application `ecom-app-angular` (Angular 19, routage, `NgModule`) ;
- installation de Bootstrap et Bootstrap Icons ;
- composants `products` et `customers`, puis réglage du routage ;
- le problème de CORS est résolu côté Inventory (voir ci-dessus).

### Sécurité du frontend

- installation de `keycloak-angular` et `keycloak-js` ;
- `app.module.ts` : fonction `initializeKeycloak` appelée par `APP_INITIALIZER` (realm `bdcc-realm`, client
  `ecom-client-ang`, `onLoad: 'check-sso'`). L'intercepteur de `keycloak-angular` ajoute l'en-tête
  `Authorization: Bearer <jwt>` aux requêtes HTTP ;
- `public/assets/silent-check-sso.html` : gère les redirections silencieuses entre Keycloak et le frontend ;
- `AuthGuard` (`KeycloakAuthGuard`) : connexion obligatoire et **rôles exigés par route** (`data: {roles: [...]}`) :
  `products` → `ADMIN`, `customers`, `orders` et `order-details` → `USER` ;
- barre de navigation avec **Login / Logout** et nom de l'utilisateur connecté ; le lien *Products* n'est affiché
  qu'aux administrateurs.

| Page de connexion Keycloak | `user1` : Customers | `admin1` : Products |
|---|---|---|
| ![Connexion](docs/images/login.png) | ![user1](docs/images/app-user1-customers.png) | ![admin1](docs/images/app-admin1-products.png) |

`user1` n'a pas le rôle `ADMIN` : la route `/products` le renvoie vers l'accueil, et même un appel direct à
l'API serait refusé par le back-end (`403`).

---

## 4. Création du micro-service Order Service

Dépendances : web, JPA, H2, Lombok, serveur de ressources OAuth2, **OpenFeign**, client Config et client Eureka
(ces deux derniers sont désactivés : `spring.cloud.config.enabled=false`, `spring.cloud.discovery.enabled=false`).

- `entities` : `Order` (table `ORDERS`, `OrderState` : `PENDING`, `CONFIRMED`, `CANCELED`, `EXECUTED`) et
  `ProductItem` (avec un champ `@Transient Product product`) ;
- `repository` : `OrderRepository` et `ProductItemRepository` ;
- `model` : `Product`, la représentation d'un produit de l'inventaire ;
- `restclients` : `InventoryRestClient`, **client OpenFeign** du micro-service Inventory ;
- `web` : `OrdersRestControllers` (`GET /api/orders` et `GET /api/orders/{id}`), qui enrichit chaque ligne de
  commande avec le produit lu dans Inventory ;
- données de test : 5 commandes de 3 lignes chacune, dans la base H2 `orders-db` (port **8088**) ;
- sécurité : mêmes classes que pour Inventory (`SecurityConfig`, `JWTAuthConverter`, CORS) et
  `@PreAuthorize("hasAuthority('USER')")`.

![Console H2 des commandes](docs/images/h2-orders.png)

### Propagation du JWT avec OpenFeign

Le frontend envoie son JWT au micro-service Order. Order appelle ensuite Inventory pour lire les produits : sans le
jeton, Inventory répondrait `401`. Le `FeignInterceptor` lit le JWT de l'utilisateur dans le `SecurityContext` et
l'ajoute à chaque appel Feign (`Authorization: Bearer ...`) : **l'identité de l'utilisateur est propagée** d'un
micro-service à l'autre.

### Frontend : commandes et détail d'une commande

- composant `orders` : tableau des commandes (id, date, état, nombre de produits) ;
- composant `order-details` : lignes de la commande (produit, prix, quantité, montant) et total.

| Orders | Order Details |
|---|---|
| ![Orders](docs/images/app-orders.png) | ![Order Details](docs/images/order-details.png) |

---

## 5. Lancer le projet

Prérequis : JDK 21, Node 22, Docker.

```bash
docker compose up -d                                   # Keycloak (8180)
python keycloak/enable-service-account.py              # compte de service du client ecom-client
./mvnw package -DskipTests                             # (Windows : mvnw.cmd)
java -jar inventory-service/target/inventory-service-1.0.0.jar   # 8087
java -jar order-service/target/order-service-1.0.0.jar           # 8088
cd ecom-app-angular && npm install && npm start        # http://localhost:4200
```

Comptes : `user1` / `1234` (rôle `USER`) et `admin1` / `1234` (rôles `USER` et `ADMIN`).

---

## 6. Tests

```bash
./mvnw test                  # tests Java
python scripts/test-e2e.py   # vérification de bout en bout (services lancés)
```

| Module | Test | Ce qui est vérifié |
|---|---|---|
| inventory-service | `JWTAuthConverterTest` | les rôles du realm deviennent des autorités |
| inventory-service | `ProductRestControllerSecurityTest` | `401` sans jeton, `403` pour `USER` sur la liste, `200` sinon |
| order-service | `OrdersRestControllersSecurityTest` | `401` sans jeton, `403` sans le rôle `USER`, commandes avec produits |
| order-service | `FeignInterceptorTest` | le JWT de l'utilisateur est renvoyé dans l'en-tête `Authorization` |

![Tests Java](docs/images/test-java.png)

![Vérification de bout en bout](docs/images/test-e2e.png)

---

## Organisation du dépôt

```
.
├── docker-compose.yml          # Keycloak
├── keycloak/                   # realm importé, activation du compte de service, test des grants
├── inventory-service/          # produits, sécurité par rôle
├── order-service/              # commandes, OpenFeign, propagation du JWT
├── ecom-app-angular/           # frontend Angular + keycloak-angular
├── scripts/test-e2e.py         # vérification de bout en bout
└── docs/                       # captures et résultats
```

## Différences avec le dépôt de référence

Le déroulé suit le TP de Hafssa Miftah Idrissi. Choix propres à cette version :

- **Spring Boot 3.4.4** et Java 21 (le dépôt de référence utilise Spring Boot 4) ;
- **Keycloak 26.0.7** (le dépôt de référence utilise la version 19.0.3) et le realm est **importé** depuis un
  fichier JSON plutôt que créé à la main dans la console ;
- Keycloak est publié sur le port **8180** ;
- CORS limité à l'origine `http://localhost:4200` (et non `*`) ;
- tests automatisés de la sécurité (`spring-security-test`) et script de vérification de bout en bout.
