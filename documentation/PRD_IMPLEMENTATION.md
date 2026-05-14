# Oyko Backend — PRD d'implémentation pour Claude Code

> Document opérationnel destiné à Claude Code pour implémenter le backend Spring Boot d'Oyko de manière itérative, sprint par sprint.
> Chaque sprint est autonome, testé, et validé avant de passer au suivant.
> Le code produit doit rester cohérent avec le profil d'un alternant ingénieur, sans surenchère architecturale ni style IA.

---

## Sommaire

1. [Préambule et contexte](#1-préambule-et-contexte)
2. [Règles de style absolues](#2-règles-de-style-absolues)
3. [Stack technique de référence](#3-stack-technique-de-référence)
4. [Architecture en couches obligatoire](#4-architecture-en-couches-obligatoire)
5. [Workflow d'itération](#5-workflow-ditération)
6. [Sprint 0 — Foundations](#6-sprint-0--foundations)
7. [Sprint 1 — Auth et Profile](#7-sprint-1--auth-et-profile)
8. [Sprint 2 — Accounts](#8-sprint-2--accounts)
9. [Sprint 3 — Categories](#9-sprint-3--categories)
10. [Sprint 4 — Transactions](#10-sprint-4--transactions)
11. [Sprint 5 — Recurring Charges](#11-sprint-5--recurring-charges)
12. [Sprint 6 — Budget agrégateur](#12-sprint-6--budget-agrégateur)
13. [Sprint 7 — Investments](#13-sprint-7--investments)
14. [Sprint 8 — Liabilities](#14-sprint-8--liabilities)
15. [Sprint 9 — Dashboard agrégateur](#15-sprint-9--dashboard-agrégateur)
16. [Sprint 10 — Bridge integration](#16-sprint-10--bridge-integration)
17. [Sprint 11 — Finitions](#17-sprint-11--finitions)
18. [Règles ArchUnit complètes](#18-règles-archunit-complètes)
19. [Conventions de tests](#19-conventions-de-tests)
20. [Checklist finale entretien](#20-checklist-finale-entretien)

---

## 1. Préambule et contexte

### 1.1 Objectif du projet

Oyko est une application web personnelle de gestion de finances (budget, transactions, patrimoine, charges fixes) développée par Antoine Moulin, alternant ingénieur EPITA chez Silogis. L'objectif est de produire un backend Spring Boot 4 / Java 25 démontrable lors d'entretiens d'alternance en banque française (BNP, SG, Natixis, BPCE, CA-TS).

### 1.2 Public cible de ce document

- **Claude Code** : agent d'implémentation qui doit suivre les sprints en respectant strictement les règles de style et d'architecture
- **Antoine** : reviewer humain qui valide chaque sprint avant le suivant
- **Stéphane David et autres recruteurs banque** : lecteurs finaux du code lors des entretiens

### 1.3 Documents de référence

Avant chaque sprint, consulter dans cet ordre :
1. `DATABASE_STRUCTURE.md` : schéma DB complet (12 tables)
2. `endpoints.md` : liste des 42 endpoints API REST
3. `TECHNICAL_DECISIONS.md` : choix techniques justifiés
4. Le présent PRD : plan d'exécution

### 1.4 Critère de succès global

À la fin des 11 sprints, le backend doit :
- Exposer les 42 endpoints fonctionnels
- Passer 100% des tests automatisés (unitaires + intégration + architecture)
- Démarrer en moins de 10 secondes
- Avoir une couverture de tests d'au moins 60% sur le code métier
- Être présentable en démo live avec un client (curl, Postman) sur tous les modules

---

## 2. Règles de style absolues

Ces règles sont **non négociables**. Tout code produit doit les respecter strictement pour rester cohérent avec un profil étudiant et éviter le style "généré par IA".

### 2.1 Commentaires

**Interdits.**

- Javadoc systématique sur toutes les méthodes publiques. La signature doit parler d'elle-même.
- Commentaires qui paraphrasent le code (`// récupère l'utilisateur depuis la base`).
- Commentaires de section type `// === USER METHODS ===` ou `// --- HELPERS ---`.
- TODO sans contexte (`// TODO: refactor`).
- Commentaires d'auteur (`// @author Antoine Moulin`).

**Autorisés et même recommandés.**

- Commentaires expliquant un **choix non évident** : `// Stockage en cents pour éviter les erreurs d'arrondi flottant`
- Commentaires sur un workaround : `// Hibernate ne supporte pas X dans cette version, on contourne avec Y`
- Commentaires sur une règle métier non triviale : `// La consultation à 90 jours est imposée par DSP2`

**Règle d'or.** Si tu hésites à mettre un commentaire, ne le mets pas. Le code doit être lisible sans.

### 2.2 Naming

**Variables.**

- Noms courts, descriptifs, sans répétition du type. `user` plutôt que `userObject`, `users` plutôt que `usersList`.
- Pas de hongrian notation (`strName`, `iCount`).
- Pas de noms verbeux du genre `userAccountWithSavingsAndCheckingForCurrentMonth`. Préfère une variable intermédiaire.

**Méthodes.**

- Verbes pour les actions : `register`, `findByEmail`, `validateToken`.
- Pas de préfixes redondants : `getUserById` plutôt que `retrieveUserByIdentifier`.
- Méthodes courtes (idéalement < 30 lignes), mais pas obsédé. Une méthode de 50 lignes claire vaut mieux que 5 méthodes de 10 lignes éparpillées.

**Classes.**

- Suffixes cohérents : `Service`, `Repository`, `Controller`, `Converter`, `Resource`, `Model`, `Request`, `Response`.

### 2.3 Patterns à éviter (sur-engineering IA)

**Interdits dans le scope V1.**

- Builder pattern partout. Utiliser les records et les constructeurs.
- Factories abstraites pour des cas simples. `new Money(123)` suffit.
- Stream chains à plus de 5 opérations. Si tu en as besoin, fais-en deux variables intermédiaires.
- Generics sophistiqués type `<T extends BaseEntity<? super U>>`. Reste simple.
- Annotations custom partout. Utilise celles de Spring/Jakarta.
- AOP, Aspects, intercepteurs custom hors `@Transactional` et `@PreAuthorize`.
- Event-driven patterns (Spring Events) sauf nécessité explicite.
- Repository custom avec QueryDSL ou Specifications partout. Utilise les méthodes dérivées Spring Data ou `@Query` JPQL simple.

**Acceptés.**

- Records Java pour DTOs et value objects.
- Streams pour transformations simples.
- Optional pour les retours nullable.
- Lombok `@Getter` `@Setter` `@RequiredArgsConstructor` (si ajouté en dépendance) ou getters/setters manuels.

### 2.4 Logs

**Règle simple.** Logger uniquement les événements importants, pas chaque étape.

**À logger.**

- Au démarrage de l'application : versions, profil actif (déjà fait par Spring Boot)
- Erreurs et exceptions catchées (warn ou error)
- Actions sensibles : inscription, connexion, suppression de données utilisateur
- Sync Bridge : début, fin, erreurs
- Webhook reçu : type, validité de signature

**À ne pas logger.**

- "Entering method X" au début de chaque méthode
- "Returning value Y" à la fin
- Le contenu complet d'un objet (sécurité, taille)
- Les mots de passe, tokens, secrets (jamais, sous aucune circonstance)
- Chaque requête HTTP entrante (Spring le fait déjà au niveau access log)

**Format.** Utiliser SLF4J avec template parameters, pas de concaténation :

```java
log.info("User {} registered successfully", userId);
log.warn("Failed login attempt for email {}", email);
```

### 2.5 Gestion des exceptions

**Hiérarchie simple.**

```
BusinessException (extends RuntimeException)
├── NotFoundException
├── ValidationException
└── ConflictException
```

Une exception métier par cas, code d'erreur explicite, message en anglais (interne) ou français (exposé).

**Ne pas faire.**

- Catch `Exception` générique sans raison.
- Catch silencieux (catch sans log ni rethrow).
- Création de hiérarchie d'exceptions à 5 niveaux.
- Custom exceptions pour des cas système (NPE, IOException).

**Faire.**

- Catch précis sur ce qu'on attend.
- Toujours soit relancer, soit logger explicitement la décision d'ignorer.
- Utiliser `@ControllerAdvice` global pour le mapping vers Problem Details.

### 2.6 Format de fichier

- Indentation : 4 espaces, pas de tabs.
- Fin de fichier : un saut de ligne final.
- Imports : groupés (java, jakarta, org.springframework, com.oyko, autres), pas d'imports en wildcards `import java.util.*`.
- Longueur de ligne : 120 caractères max.
- Pas de fichier à plus de 300 lignes (sauf cas justifié).

### 2.7 Tests

**Style.**

- Méthodes nommées en anglais avec convention `should_doSomething_when_condition` ou `nominalCase_returnsExpected`.
- AAA (Arrange / Act / Assert) explicite, blocs visuellement séparés.
- Une assertion par test si possible, plusieurs si elles testent le même comportement.
- Pas de logique dans les tests (if, for, while) : si tu as besoin de boucler, c'est probablement un mauvais test.

**Exemple correct.**

```java
@Test
void shouldRegisterUser_whenEmailNotTaken() {
    // Arrange
    var request = new RegisterRequest("alice@oyko.space", "ValidPassword12");
    
    // Act
    var user = authService.register(request);
    
    // Assert
    assertThat(user.email()).isEqualTo("alice@oyko.space");
    assertThat(userRepository.existsByEmail("alice@oyko.space")).isTrue();
}
```

---

## 3. Stack technique de référence

### 3.1 Versions imposées

| Composant | Version |
|---|---|
| Java | 25 LTS |
| Spring Boot | 4.0.x (dernière stable) |
| Maven | via wrapper (mvnw) |
| PostgreSQL | 16 |
| Hibernate | 7.x (fourni par Spring Boot) |
| Flyway | 11.x |
| JJWT | 0.12.6 |
| JUnit | 5 (Jupiter) |
| AssertJ | 3.x |
| Mockito | 5.x |
| Testcontainers | 1.20.x |
| WireMock | 3.x |
| ArchUnit | 1.3.x |

### 3.2 Starters Spring Boot à utiliser

```xml
spring-boot-starter-web
spring-boot-starter-data-jpa
spring-boot-starter-security
spring-boot-starter-validation
spring-boot-starter-actuator
spring-boot-starter-test
```

### 3.3 Dépendances complémentaires

```xml
postgresql                      <!-- driver JDBC -->
flyway-core                     <!-- migrations -->
flyway-database-postgresql      <!-- Flyway 11+ requiert ce module -->
jjwt-api / jjwt-impl / jjwt-jackson 0.12.6
testcontainers (junit-jupiter, postgresql)
wiremock-standalone 3.x
archunit-junit5 1.3.0
```

### 3.4 À ne pas utiliser

- **Lombok complexe** : `@Builder`, `@SuperBuilder`, `@Slf4j` partout. Garder simple, juste constructor injection par appel explicite ou records.
- **MapStruct** : pour V1, mapping à la main. À considérer plus tard si répétition fatigante.
- **QueryDSL** : pas de requêtes complexes au point d'en avoir besoin.
- **Spring HATEOAS** : surdimensionné pour le scope.
- **OpenFeign** : on utilise RestClient pour Bridge (synchrone, pas besoin de réactivité).

---

## 4. Architecture en couches obligatoire

### 4.1 Structure des packages (référence absolue)

```
com.oyko
├── OykoBackendApplication.java
├── auth/
│   ├── presentation/
│   │   ├── api/
│   │   │   ├── request/    (RegisterRequest, LoginRequest, etc.)
│   │   │   └── response/   (UserResponse, TokenResponse, etc.)
│   │   └── rest/           (AuthResource, ProfileResource)
│   ├── domain/
│   │   ├── service/        (AuthService, JwtService)
│   │   └── entity/         (User, RefreshToken — POJO purs)
│   ├── data/
│   │   ├── model/          (UserModel, RefreshTokenModel — JPA)
│   │   └── repository/     (UserRepository, RefreshTokenRepository)
│   └── converter/          (UserConverter)
├── account/
│   └── [même structure]
├── transaction/
│   └── [même structure]
├── recurring/
│   └── [même structure]
├── bank/
│   ├── [même structure]
│   └── infrastructure/
│       ├── bridge/       (BridgeSandboxClient)
│       └── mock/         (MockBankAggregatorClient)
├── patrimony/
│   └── [même structure]
└── shared/
    ├── config/             (configurations Spring)
    ├── exception/          (BusinessException, NotFoundException, etc.)
    ├── security/           (SecurityConfig, JwtAuthenticationFilter)
    └── money/              (Money record si nécessaire)
```

### 4.2 Responsabilités par couche

**`presentation/api/`** : DTOs. Records purs avec validation Jakarta. Aucune logique métier.

**`presentation/rest/`** : Controllers REST. Reçoivent les DTOs, appellent les services, retournent les responses. Une méthode par endpoint. Aucune logique métier.

**`domain/service/`** : Services métier. Toute la logique métier vit ici. Annotés `@Service` et `@Transactional`. Utilisent les repositories via leurs interfaces. Aucune annotation HTTP, aucune annotation JPA, aucun import Jakarta.

**`domain/entity/`** : Entités métier (POJO purs ou records). Pas d'annotation JPA, pas de dépendance framework. Peuvent porter des méthodes métier.

**`data/model/`** : Entités JPA. Annotées `@Entity`, `@Table`, `@Column`. Aucune logique métier complexe (max validations triviales sur setters).

**`data/repository/`** : Interfaces Spring Data JPA. Méthodes dérivées ou `@Query` JPQL. Aucune logique métier.

**`converter/`** : Conversion entre Entity (domain) et Model (data). Aussi conversion entre DTO et Entity si nécessaire. Annotés `@Component`. Stateless.

### 4.3 Règles de dépendances inter-couches

Une couche peut dépendre uniquement des couches "en dessous" dans cet ordre :

```
presentation/rest → domain/service → data/repository
presentation/api → domain/entity
domain/service → domain/entity
domain/service → data/repository (via interface)
converter → domain/entity + data/model
```

**Interdictions strictes.**

- `domain/service` ne dépend jamais de `presentation/`
- `domain/entity` ne dépend jamais de `data/`
- `presentation/rest` ne dépend jamais de `data/`
- `data/model` ne dépend jamais de `domain/entity`

Ces règles seront enforced par ArchUnit dès le Sprint 0.

---

## 5. Workflow d'itération

### 5.1 Comment Claude Code doit procéder

Pour chaque sprint :

**1. Lire la définition du sprint dans ce document.**

**2. Avant de coder, lister :**
- Les fichiers à créer
- Les règles ArchUnit à ajouter ou modifier
- Les tests à écrire
- Les critères d'acceptation

**3. Implémenter dans cet ordre strict :**
1. Migration Flyway si nouvelle table (Sprint 0 a déjà tout fait)
2. `data/model/` (entité JPA)
3. `data/repository/` (interface Spring Data)
4. `domain/entity/` (POJO domaine)
5. `converter/` (mapping Model ↔ Entity)
6. `domain/service/` (logique métier)
7. Tests unitaires du service (sans Spring)
8. `presentation/api/` (DTOs request/response)
9. `presentation/rest/` (controller)
10. Tests d'intégration du controller (avec Spring)
11. Mise à jour règles ArchUnit si nécessaire

**4. À la fin du sprint :**
- Lancer `./mvnw clean verify`
- Tous les tests doivent passer
- Toutes les règles ArchUnit doivent passer
- Faire un commit avec message conventionnel

### 5.2 Convention de commits

Format Conventional Commits :

```
feat(auth): add login endpoint
fix(transaction): correct N+1 query on category fetch
test(account): add bulk delete integration test
docs(adr): document JWT vs OAuth2 decision
refactor(bridge): extract HMAC verification
chore(deps): update Spring Boot to 4.0.1
```

### 5.3 Critères de validation entre sprints

Antoine valide manuellement chaque sprint avant le suivant. Critères de validation :

- Tous les tests passent en CI locale (`./mvnw verify`)
- Le code respecte les règles de style (section 2)
- ArchUnit ne signale aucune violation
- Les endpoints du sprint répondent correctement à des appels curl manuels

---

## 6. Sprint 0 — Foundations

**Durée estimée.** 1-2 jours.

**Objectif.** Mettre en place le socle technique : configuration, migrations DB, exception handling global, règles ArchUnit, infrastructure de tests.

À l'issue du sprint, l'application démarre, applique toutes les migrations DB, expose `/actuator/health`, et tous les tests d'architecture passent.

### 6.1 Tâches

**T0.1 : Vérification setup**

Vérifier que :
- Java 25 disponible (`java -version`)
- Maven wrapper fonctionne (`./mvnw -v`)
- PostgreSQL accessible en local (Docker recommandé)
- Le projet généré par Spring Initializr est sain (`./mvnw clean install`)

**T0.2 : Configuration application.yml**

Créer `src/main/resources/application.yml` avec :

- Datasource PostgreSQL (URL, user, password via variables d'environnement)
- JPA : `ddl-auto: validate`, `show-sql: true` en dev
- Flyway activé, locations `classpath:db/migration`
- Spring Boot Actuator : exposer `/health`, `/info`
- Logging : `com.oyko: DEBUG` en dev
- Profils `dev` et `test` séparés

**T0.3 : Migrations Flyway V1 à V9**

Copier les 9 fichiers SQL depuis `DATABASE_STRUCTURE.md` dans `src/main/resources/db/migration/` :

- V1__create_auth_tables.sql
- V2__create_bridge_tables.sql
- V3__create_account_tables.sql
- V4__create_transaction_tables.sql
- V5__create_recurring_charges_table.sql
- V6__create_patrimony_tables.sql
- V7__create_audit_log_table.sql
- V8__create_triggers.sql
- V9__insert_default_categories.sql

**T0.4 : Structure de packages**

Créer l'arborescence vide pour tous les modules selon section 4.1.

**T0.5 : Hiérarchie d'exceptions**

Créer dans `shared/exception/` :

```java
// BusinessException.java
public class BusinessException extends RuntimeException {
    private final String code;
    
    public BusinessException(String code, String message) {
        super(message);
        this.code = code;
    }
    
    public String getCode() {
        return code;
    }
}
```

Plus `NotFoundException`, `ValidationException`, `ConflictException` qui étendent `BusinessException`.

**T0.6 : Global exception handler**

Créer `shared/exception/GlobalExceptionHandler.java` annoté `@RestControllerAdvice`.

Gérer au minimum :
- `BusinessException` → Problem Details avec le code et le message
- `NotFoundException` → 404
- `ValidationException` → 400
- `ConflictException` → 409
- `MethodArgumentNotValidException` (Bean Validation) → 400 avec liste des erreurs
- `Exception` générique → 500 (sans exposer le message interne)

Format des réponses : ProblemDetail Spring Boot 3+ (RFC 7807).

**T0.7 : Configuration tests d'intégration avec Testcontainers**

Créer `src/test/java/com/oyko/AbstractIntegrationTest.java` :

```java
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers
public abstract class AbstractIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16")
        .withDatabaseName("oyko_test")
        .withUsername("test")
        .withPassword("test");
    
    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }
}
```

**T0.8 : Règles ArchUnit initiales**

Créer `src/test/java/com/oyko/architecture/ArchitectureTest.java` avec les règles décrites en section 18 (mode strict dès le départ).

**T0.9 : Vérification finale**

Lancer `./mvnw clean verify`. Doit :
- Compiler sans warning
- Démarrer le container Postgres
- Appliquer toutes les migrations
- Tous les tests d'architecture passent
- L'application démarre et `/actuator/health` répond `{"status":"UP"}`

### 6.2 Critères d'acceptation Sprint 0

- [ ] `./mvnw clean verify` passe à 100%
- [ ] 12 tables créées dans PostgreSQL après démarrage
- [ ] 17 catégories système insérées
- [ ] `/actuator/health` répond UP
- [ ] Aucune violation ArchUnit
- [ ] Aucun warning de compilation

---

## 7. Sprint 1 — Auth et Profile

**Durée estimée.** 3-5 jours.

**Objectif.** Module auth complet et fonctionnel : inscription, connexion, refresh JWT, profil utilisateur. Spring Security configuré avec JWT.

À l'issue du sprint, un utilisateur peut s'inscrire, se connecter, récupérer son profil, et le modifier, le tout via API REST authentifiée.

### 7.1 Tâches

**T1.1 : Module data**

Créer :
- `auth/data/model/UserModel.java` : entité JPA mappant la table `users` complète (auth + profil)
- `auth/data/model/RefreshTokenModel.java` : entité JPA pour `refresh_tokens`
- `auth/data/repository/UserRepository.java` : interface Spring Data avec `findByEmail`, `existsByEmail`
- `auth/data/repository/RefreshTokenRepository.java` : avec `findByTokenHash`

Sur `UserModel` : annotation `@SQLRestriction("deleted_at IS NULL")`.

**T1.2 : Module domain**

Créer :
- `auth/domain/entity/User.java` : record domaine pur (sans JPA)
- `auth/domain/entity/RefreshToken.java` : record domaine pur

**T1.3 : Converter**

Créer `auth/converter/UserConverter.java` avec méthodes `toDomain` et `toModel`.

**T1.4 : Service JWT**

Créer `auth/domain/service/JwtService.java` :

- Méthode `generateAccessToken(UUID userId, String email)` → JWT signé HMAC SHA-256, durée 15 min
- Méthode `generateRefreshToken()` → UUID random + hash SHA-256 stocké
- Méthode `validateAccessToken(String token)` → vérifie signature et expiration
- Méthode `extractUserId(String token)` → retourne UUID

Configuration `JwtProperties` via `@ConfigurationProperties("oyko.jwt")`.

**T1.5 : Service Auth**

Créer `auth/domain/service/AuthService.java` avec méthodes :

- `register(RegisterRequest)` : vérifie email pas pris, hash password avec bcrypt, insert user
- `login(LoginRequest)` : vérifie credentials, génère access + refresh tokens, persiste refresh
- `refresh(String refreshTokenValue)` : vérifie refresh token, génère nouveau couple
- `logout(String refreshTokenValue)` : marque refresh token comme révoqué
- `getCurrentUser(UUID userId)` : retourne le User
- `updateProfile(UUID userId, UpdateProfileRequest)` : mise à jour profil
- `resetData(UUID userId, String password)` : suppression cascade de toutes les données user

**T1.6 : Configuration Spring Security**

Créer `shared/security/SecurityConfig.java` :

- `@Configuration` + `@EnableWebSecurity`
- Bean `SecurityFilterChain` : CSRF disabled, stateless session, JWT filter en premier
- Routes publiques : `/api/v1/auth/**`, `/actuator/**`
- Toutes les autres routes : authentication required
- Bean `PasswordEncoder` : BCryptPasswordEncoder avec strength 12

**T1.7 : JWT Authentication Filter**

Créer `shared/security/JwtAuthenticationFilter.java` :

- Extends `OncePerRequestFilter`
- Extrait le token du header `Authorization: Bearer ...`
- Valide via `JwtService`
- Si valide : place `UsernamePasswordAuthenticationToken` dans `SecurityContext` avec userId comme principal
- Sinon : continue le filter chain sans authentification

**T1.8 : DTOs presentation**

Créer dans `auth/presentation/api/request/` :
- `RegisterRequest` (email, password, prenom, nom) avec validations Jakarta
- `LoginRequest`
- `RefreshRequest`
- `UpdateProfileRequest` (tous champs optionnels pour partial update)
- `ResetDataRequest` (password)

Dans `auth/presentation/api/response/` :
- `MeResponse` (id, email, prenom, nom, onboardingCompleted)
- `ProfileResponse` (tous les champs profil)
- `TokenResponse` (user MeResponse + accessToken + refreshToken)

**T1.9 : Controllers**

Créer `auth/presentation/rest/AuthResource.java` :

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `POST /api/v1/auth/refresh`
- `POST /api/v1/auth/logout`

Créer `auth/presentation/rest/ProfileResource.java` :

- `GET /api/v1/me`
- `GET /api/v1/profile`
- `PUT /api/v1/profile`
- `POST /api/v1/profile/reset`

Récupération du userId authentifié via `@AuthenticationPrincipal UUID userId`.

**T1.10 : Tests unitaires AuthService**

Créer `auth/AuthServiceTest.java` (sans `@SpringBootTest`, juste Mockito) :

- `shouldRegisterUser_whenEmailNotTaken`
- `shouldThrowConflict_whenEmailAlreadyExists`
- `shouldThrowValidation_whenPasswordTooShort`
- `shouldLogin_whenCredentialsValid`
- `shouldThrowUnauthorized_whenPasswordIncorrect`
- `shouldHashPassword_beforeStoring`

**T1.11 : Tests d'intégration**

Créer `auth/AuthResourceIntegrationTest.java` extends `AbstractIntegrationTest` :

- Test du flow complet register → login → /me → refresh → logout
- Test register avec email déjà pris (409)
- Test login avec mauvais password (401)
- Test /me sans token (401)
- Test /me avec token invalide (401)
- Test PUT /profile (200, vérifier modification en DB)

**T1.12 : Mise à jour ArchUnit**

Ajouter règles spécifiques auth si nécessaire (voir section 18).

### 7.2 Critères d'acceptation Sprint 1

- [ ] Les 9 endpoints auth + profile fonctionnent (testés au curl)
- [ ] Le JWT est valide (vérifiable sur jwt.io avec le secret)
- [ ] Password jamais retourné en réponse (toutes routes)
- [ ] Refresh token jamais stocké en clair en base (hash SHA-256)
- [ ] Tests unitaires : 6+ tests, tous verts
- [ ] Tests d'intégration : 5+ scénarios, tous verts
- [ ] ArchUnit : aucune violation
- [ ] Coverage AuthService : > 80%

---

## 8. Sprint 2 — Accounts

**Durée estimée.** 1-2 jours.

**Objectif.** CRUD complet des comptes bancaires.

### 8.1 Tâches

**T2.1 : Module data**

- `account/data/model/AccountModel.java`
- `account/data/repository/AccountRepository.java` avec `findAllByUserId`, `findByIdAndUserId`

**T2.2 : Module domain**

- `account/domain/entity/Account.java`
- `account/domain/entity/AccountType.java` (enum)

**T2.3 : Converter**

- `account/converter/AccountConverter.java`
- Mapping enum DB `CHECKING` ↔ API `courant` etc.

**T2.4 : Service**

`account/domain/service/AccountService.java` :

- `listAccounts(UUID userId)` → liste filtrée par user
- `createAccount(UUID userId, CreateAccountRequest)`
- `updateAccount(UUID userId, UUID accountId, UpdateAccountRequest)` avec vérif ownership
- `deleteAccount(UUID userId, UUID accountId)` (soft delete)

**T2.5 : DTOs**

- `CreateAccountRequest` (nom, banque, type, solde)
- `UpdateAccountRequest` (tous optionnels)
- `AccountResponse` (id, nom, banque, type, solde)

**T2.6 : Controller**

`account/presentation/rest/AccountResource.java` :

- `GET /api/v1/accounts`
- `POST /api/v1/accounts`
- `PUT /api/v1/accounts/{id}`
- `DELETE /api/v1/accounts/{id}`

**T2.7 : Tests**

- `AccountServiceTest` (Mockito) : 5+ tests dont vérification ownership (un user ne peut pas modifier le compte d'un autre)
- `AccountResourceIntegrationTest` : CRUD complet + cas 404

### 8.2 Critères d'acceptation Sprint 2

- [ ] 4 endpoints fonctionnels
- [ ] Vérification ownership systématique (un user A ne peut pas accéder aux comptes du user B)
- [ ] Soft delete vérifié (DELETE puis GET retourne vide)
- [ ] Tests > 80% coverage AccountService
- [ ] ArchUnit OK

---

## 9. Sprint 3 — Categories

**Durée estimée.** 1 jour.

**Objectif.** CRUD catégories utilisateur + lecture des catégories système.

### 9.1 Tâches

**T3.1 à T3.6** : suivre le pattern du Sprint 2, en adaptant :

- `transaction_categories` model et repository
- Séparation catégories système (`is_system = true`, `user_id = null`) et utilisateur
- `GET /api/v1/categories` retourne union des deux pour l'utilisateur
- `POST /api/v1/categories` : `is_system = false`, lié au user
- `DELETE` : interdit pour les catégories système (renvoyer 403)
- `PUT` : interdit pour les catégories système

**T3.7 : Tests spécifiques catégories**

- Catégorie système non modifiable
- Catégorie système non supprimable
- Catégorie utilisateur : pas de doublon de nom pour même user
- Budget mensuel optionnel et positif
- Budget interdit sur catégorie de revenu

### 9.2 Critères d'acceptation Sprint 3

- [ ] 4 endpoints fonctionnels
- [ ] Catégories système protégées
- [ ] Validation budget cohérente
- [ ] Tests OK, ArchUnit OK

---

## 10. Sprint 4 — Transactions

**Durée estimée.** 3 jours.

**Objectif.** CRUD transactions + filtres + pagination + import CSV.

C'est le sprint le plus dense fonctionnellement. Prendre son temps.

### 10.1 Tâches

**T4.1 à T4.3** : Model, repository, domain entity classiques.

`TransactionRepository` doit avoir :

```java
@Query("""
    SELECT t FROM TransactionModel t
    WHERE t.accountId IN :accountIds
      AND (:categoryId IS NULL OR t.categoryId = :categoryId)
      AND (:startDate IS NULL OR t.transactionDate >= :startDate)
      AND (:endDate IS NULL OR t.transactionDate <= :endDate)
      AND (:search IS NULL OR LOWER(t.label) LIKE LOWER(CONCAT('%', :search, '%')))
    ORDER BY t.transactionDate DESC
""")
Page<TransactionModel> findByFilters(
    List<UUID> accountIds,
    UUID categoryId,
    LocalDate startDate,
    LocalDate endDate,
    String search,
    Pageable pageable
);
```

**T4.4 : Converter**

- Mapping enum `transaction_type` DB ↔ API `depense`/`revenu`/`fixe`
- Calcul du `type` API depuis signe du montant + `transaction_type` DB

**T4.5 : Service**

`TransactionService` méthodes :

- `listTransactions(UUID userId, TransactionFilters, Pageable)`
- `createTransaction(UUID userId, CreateTransactionRequest)` : vérif ownership account + category
- `updateTransaction(UUID userId, UUID id, UpdateTransactionRequest)` : seul le `category_id` modifiable en V1
- `deleteTransaction(UUID userId, UUID id)` (soft delete)
- `bulkDelete(UUID userId, List<UUID> ids)`
- `importTransactions(UUID userId, ImportTransactionsRequest)` : batch insert, retourne count

**T4.6 : Filtres temporels**

Service helper pour transformer `period=this-month` en `(startDate, endDate)`. Patterns à supporter :
- `this-week`, `this-month`, `last-month`, `all`
- `startDate=2026-05-01&endDate=2026-05-31` (priorité si fournis)

**T4.7 : DTOs**

- `CreateTransactionRequest` (montant, categorieId, compteId, description, dateTransaction)
- `UpdateTransactionRequest` (categorieId)
- `BulkDeleteRequest` (ids)
- `ImportTransactionsRequest` (transactions[], compteId)
- `TransactionResponse` (id, description, montant, dateTransaction, categorieId, categorieNom, categorieIcone, compteId, compteNom, type)
- `TransactionListResponse` (transactions[], total, limit, offset)
- `ImportResponse` (imported, skipped)

**T4.8 : Controller**

6 endpoints comme défini dans `endpoints.md`.

**T4.9 : Tests**

- TransactionServiceTest : 8+ tests
- TransactionResourceIntegrationTest : 6+ scénarios dont pagination, filtres, import CSV

**T4.10 : Test d'archi spécifique**

Ajouter règle ArchUnit : "TransactionService ne doit pas dépendre directement de AccountRepository". Si besoin de vérifier l'ownership du compte, passer par `AccountService`.

### 10.2 Critères d'acceptation Sprint 4

- [ ] 6 endpoints fonctionnels
- [ ] Pagination effective (testée avec 100 transactions)
- [ ] Filtres par catégorie, compte, période, search fonctionnels
- [ ] Import CSV de 50 transactions en un appel testé
- [ ] Idempotence import (re-import = pas de doublon, géré par external_id si présent)
- [ ] ArchUnit OK incluant nouvelle règle

---

## 11. Sprint 5 — Recurring Charges

**Durée estimée.** 2 jours.

**Objectif.** CRUD charges fixes + agrégations + toggle + calcul de prochaine occurrence.

### 11.1 Tâches

**T5.1 à T5.5** : Pattern classique model/repo/domain/converter/service.

**T5.6 : Service avec calculs**

`RecurringChargeService` méthodes :

- `listCharges(UUID userId)` → retourne charges + timeline + répartitionCategories + totaux
- `createCharge(UUID userId, CreateRecurringChargeRequest)` : calcule `next_occurrence_date` à la création
- `toggleActive(UUID userId, UUID id)` (PATCH)
- `updateCharge(UUID userId, UUID id, UpdateRecurringChargeRequest)`
- `deleteCharge(UUID userId, UUID id)` (soft delete)

Helper interne `NextOccurrenceCalculator` :

```java
LocalDate calculate(Frequency frequency, Integer dayOfMonth, Integer monthOfYear, LocalDate from);
```

- MONTHLY : prochain jour `dayOfMonth` à partir de `from`
- QUARTERLY : tous les 3 mois
- SEMI_ANNUAL : tous les 6 mois
- ANNUAL : prochain `monthOfYear` + `dayOfMonth`

**T5.7 : Agrégations**

Calculer côté service (pas en SQL pour rester simple V1) :
- `coutMensuel` = `amount_cents` normalisé en mensuel (divisé par 3 si QUARTERLY, par 6 si SEMI_ANNUAL, par 12 si ANNUAL)
- `coutAnnuel` = `coutMensuel * 12`
- `totalMensuel` = somme des `coutMensuel` des charges actives
- `totalAnnuel` = somme des `coutAnnuel`
- `repartitionCategories` = groupBy categorie, somme des `coutMensuel`
- `timeline` = liste des 12 prochaines occurrences ordonnées par date

**T5.8 : DTOs et Controller**

5 endpoints comme défini dans `endpoints.md`.

**T5.9 : Tests**

- Tests calcul `next_occurrence_date` (cas limites : 31 février, fin d'année, etc.)
- Tests agrégations
- Tests CRUD

### 11.2 Critères d'acceptation Sprint 5

- [ ] 5 endpoints fonctionnels
- [ ] Calcul `next_occurrence_date` correct pour les 4 fréquences
- [ ] Agrégations cohérentes (totaux = somme manuelle)
- [ ] Toggle PATCH fonctionnel
- [ ] Tests > 80% coverage service

---

## 12. Sprint 6 — Budget agrégateur

**Durée estimée.** 1 jour.

**Objectif.** Endpoint `GET /api/v1/budget?month=&year=` qui agrège profile + revenus + enveloppes + charges fixes + transactions du mois.

### 12.1 Tâches

**T6.1 : Service**

Créer `transaction/domain/service/BudgetService.java` ou un module dédié `budget/` (recommandé pour éviter de polluer transaction).

Méthode `getBudget(UUID userId, int month, int year)` :

1. Charge le profil utilisateur (revenus)
2. Charge les catégories de dépense avec leur `monthly_budget_cents`
3. Charge les charges fixes actives
4. Pour chaque charge, détermine `estPreleve` selon le jour courant et `day_of_month`
5. Charge les transactions du mois (start = 1er du mois, end = dernier jour)
6. Calcule `totalChargesFixes`
7. Retourne `BudgetResponse` agrégé

**T6.2 : Optimisation**

Une seule transaction `@Transactional(readOnly = true)`. Toutes les lectures en parallèle si possible, sinon séquentielles avec un seul EntityManager.

Pas de logique métier dans le controller : tout est dans le service.

**T6.3 : Tests**

- Test agrégation correcte pour un user avec données
- Test cas vide (user sans rien)
- Test calcul `estPreleve` (charge prélevée si `day_of_month <= today.dayOfMonth`)

### 12.2 Critères d'acceptation Sprint 6

- [ ] Endpoint fonctionnel
- [ ] Données cohérentes avec un dataset de test
- [ ] Performance < 200ms sur dataset de 100 transactions

---

## 13. Sprint 7 — Investments

**Durée estimée.** 2 jours.

**Objectif.** CRUD investissements + calculs plus-value + agrégations.

### 13.1 Tâches

**T7.1 à T7.5** : Pattern classique sur `patrimony_assets`.

**T7.6 : Service avec calculs**

Pour chaque investissement, calculer :
- `valeurActuelle` = `current_value_cents` (déjà stockée)
- `valeurAchat` = `purchase_price_per_unit_cents * quantity` si présent, sinon `purchase_amount_cents`
- `plusValue` = `valeurActuelle - valeurAchat`
- `plusValuePercent` = `(plusValue / valeurAchat) * 100` (deux décimales)

Agrégations globales :
- `valeurTotale` = somme `valeurActuelle`
- `totalInvesti` = somme `valeurAchat`
- `plusValueTotale` = `valeurTotale - totalInvesti`
- `plusValuePercent` global
- `repartitionParType` = groupBy `asset_type`, somme par groupe + pourcentages

**T7.7 : DTOs et Controller**

4 endpoints comme défini.

**T7.8 : Tests**

- Tests calculs plus-value (cas positive, négative, neutre)
- Tests agrégations
- Tests CRUD

### 13.2 Critères d'acceptation Sprint 7

- [ ] 4 endpoints fonctionnels
- [ ] Calculs financiers exacts (vérifier avec quelques cas manuels)
- [ ] Tests OK

---

## 14. Sprint 8 — Liabilities

**Durée estimée.** 1-2 jours.

**Objectif.** CRUD dettes + calcul `prochainPrelevement`.

### 14.1 Tâches

**T8.1 à T8.6** : Pattern classique sur `patrimony_liabilities`.

**T8.7 : Calcul prochainPrelevement**

Helper : `LocalDate calculateNextPayment(int dayOfMonth, LocalDate today)` :
- Si `dayOfMonth > today.dayOfMonth` : ce mois-ci
- Sinon : mois prochain
- Gérer le cas `dayOfMonth = 31` sur février (utiliser dernier jour du mois)

**T8.8 : Agrégations**

- `totalCapitalRestant`
- `totalMensualites`

**T8.9 : Conversions taux**

DB stocke en basis points (325 = 3,25%), API expose en pourcentage. Converter dans le mapping.

### 14.2 Critères d'acceptation Sprint 8

- [ ] 4 endpoints fonctionnels
- [ ] Conversion taux DB ↔ API correcte
- [ ] Calcul `prochainPrelevement` correct (cas limite mois court)
- [ ] Tests OK

---

## 15. Sprint 9 — Dashboard agrégateur

**Durée estimée.** 1 jour.

**Objectif.** Endpoint `GET /api/v1/dashboard` qui agrège vue d'ensemble.

### 15.1 Tâches

**T9.1 : Service**

`DashboardService.getDashboard(UUID userId)` agrège :
- Profil
- Liste des comptes
- Catégories
- Charges fixes (prochaine échéance pour chaque)
- 10 dernières transactions
- Totaux patrimoine (assets + liabilities)

**T9.2 : Optimisation**

Une seule lecture transactionnelle. Si la requête dépasse 300ms sur dataset normal, optimiser avec des projections JPA dédiées.

**T9.3 : Tests**

- Test dataset complet
- Test user nouveau (presque tout vide)

### 15.2 Critères d'acceptation Sprint 9

- [ ] Endpoint fonctionnel
- [ ] Performance < 300ms sur dataset de test
- [ ] Tests OK

---

## 16. Sprint 10 — Bank Aggregator integration (Bridge sandbox + mock)

**Durée estimée.** 2-3 jours.

**Objectif.** Intégration de l'API d'agrégation bancaire via une interface
`BankAggregatorClient` avec deux implémentations :
- `BridgeSandboxClient` : intégration Bridge en mode sandbox (banques
  de test, pas de KYB requis)
- `MockBankAggregatorClient` : données fixtures réalistes pour
  développement local et démo entretien

Le code métier (BankSyncService, controllers) est totalement
indépendant du provider via injection de l'interface.

A la fin du sprint, l'application supporte les deux modes via
configuration et l'on peut switcher de l'un à l'autre par une
variable d'environnement, sans changement de code.

### 16.1 Tâches

**T10.1 : Module data + domain**

- `BridgeConnectionModel`, repository
- `BridgeWebhookReceivedModel`, repository (insert-only, pas d'update)
- Domain entities

**T10.2 : Interface BankAggregatorClient et implémentations**

Dans `bank/domain/service/BankAggregatorClient.java` :

```java
public interface BankAggregatorClient {
    String createConnectUrl(UUID userId, String callbackUrl);
    BankConnectionResult finalizeConnection(String externalReference);
    SyncResult syncTransactions(String accessToken, String externalAccountId);
    List<BankAccount> fetchAccounts(String accessToken);
    void revokeConnection(String externalConnectionId);
}
```

Deux implémentations à fournir :

a) `bank/infrastructure/bridge/BridgeSandboxClient.java`
   - @Component
   - @ConditionalOnProperty(name = "oyko.bank.provider", havingValue = "bridge")
   - Utilise RestClient pour appeler https://api.bridgeapi.io/v3
   - Lit les credentials depuis BridgeProperties (clientId, clientSecret)
   - Banques de test fournies par Bridge sandbox

b) `bank/infrastructure/mock/MockBankAggregatorClient.java`
   - @Component
   - @ConditionalOnProperty(name = "oyko.bank.provider", havingValue = "mock", matchIfMissing = true)
   - Retourne des données fixtures depuis src/main/resources/mock-data/
   - Génère 1 banque fictive avec 2 comptes et 30 transactions sur 3 mois
   - Pas d'appel HTTP, exécution instantanée

**T10.3 : Configuration multi-provider**

Dans application.yml :

```yaml
oyko:
  bank:
    provider: ${BANK_PROVIDER:mock}  # défaut "mock" pour le dev local
```

Dans application-dev.yml :

```yaml
oyko:
  bank:
    provider: mock
```

Dans application-test.yml :

```yaml
oyko:
  bank:
    provider: mock
```

Pour activer Bridge sandbox en dev :

```bash
BANK_PROVIDER=bridge ./mvnw spring-boot:run
```

Les credentials Bridge sandbox sont fournis via .env (gitignoré).

**T10.4 : Service de sync**

`BankSyncService.sync(UUID userId, UUID bridgeConnectionId)` :

1. Décrypte access_token
2. Appelle `BankAggregatorClient.syncTransactions`
3. Pour chaque transaction reçue, idempotence via `external_id` : insert ou update
4. Update last_sync_at sur bridge_connection

**T10.5 : WebhookService (préparation V2)**

L'endpoint /bank/webhook existe mais reste un stub en V1 :

- Bridge sandbox ne fournit pas de webhooks
- Mock provider ne génère pas de webhooks (sync 100% manuelle)
- Le code HMAC + traitement est implémenté pour anticiper V2 mais
  jamais déclenché en V1

Code à produire malgré tout :
- WebhookService.processWebhook(signature, body) avec validation HMAC
- Insert systématique en bridge_webhooks_received (audit)
- Tests unitaires de la signature HMAC (cas valide / invalide)

L'endpoint répond 200 même sans déclenchement réel, pour permettre
à Bridge de valider la configuration le jour où on passe en V2 prod.

**T10.6 : Encryption converter**

`shared/security/EncryptedStringConverter.java` implements `AttributeConverter<String, String>` :

- AES-256-GCM
- Clé depuis env `OYKO_ENCRYPTION_KEY`
- IV random à chaque chiffrement, prépendé au ciphertext

Appliqué via `@Convert(converter = EncryptedStringConverter.class)` sur les colonnes tokens Bridge.

**T10.7 : DTOs et Controllers**

3 endpoints : `/bank/connect`, `/bank/sync`, `/bank/webhook`.

Important : `/bank/webhook` n'est PAS sous JWT auth (différent contexte). Exclu dans SecurityConfig.

**T10.8 : Tests**

Tests unitaires :
- BridgeSandboxClient : appels HTTP mockés via WireMock
  (réponses Bridge fixtures dans test/resources/bridge-responses/)
- MockBankAggregatorClient : génération de données réalistes
  (vérification déterminisme, formats, plages de dates)
- WebhookService : signature HMAC valide / invalide / timing-safe
- EncryptedStringConverter : round-trip chiffrement / déchiffrement

Tests d'intégration :
- Test E2E avec mock provider activé (sync, retrieve transactions)
- Test E2E avec Bridge sandbox activé (skipped si BANK_PROVIDER != bridge)

Annotation @EnabledIfEnvironmentVariable pour skipper les tests
Bridge si les credentials sandbox ne sont pas disponibles en CI.

### 16.2 Critères d'acceptation Sprint 10

- [ ] Interface BankAggregatorClient définie et stable
- [ ] BridgeSandboxClient fonctionnel avec leur sandbox (testé avec
  un compte de test Bridge)
- [ ] MockBankAggregatorClient fonctionnel avec données réalistes
- [ ] Switch fonctionnel via oyko.bank.provider (testé : mock vers bridge vers mock)
- [ ] 3 endpoints répondent correctement dans les deux modes
- [ ] Tokens chiffrés en base (même en mode mock pour cohérence)
- [ ] Idempotence sync vérifiée dans les deux modes
- [ ] Tests unitaires + intégration OK
- [ ] Documentation du choix Bridge vs Mock dans le README

---

## 17. Sprint 11 — Finitions

**Durée estimée.** 1-2 jours.

**Objectif.** OpenAPI documentation, Docker, README, tests finaux.

### 17.1 Tâches

**T11.1 : OpenAPI**

Ajouter dépendance `springdoc-openapi-starter-webmvc-ui`. Vérifier que `/swagger-ui.html` expose tous les endpoints.

Ajouter `@Operation` et `@ApiResponse` sur les endpoints critiques pour la doc.

**T11.2 : Dockerfile**

Multi-stage build comme dans `SPRING_BOOT_GUIDE.md`.

**T11.3 : docker-compose pour dev**

PostgreSQL + l'application en `docker-compose.yml`.

**T11.4 : README**

Sections :
- Description du projet
- Prérequis (Java 25, Docker)
- Lancement local (3 commandes max)
- Lancement des tests
- Structure du projet
- Décisions techniques (lien vers TECHNICAL_DECISIONS.md)
- Roadmap V2

**T11.5 : Audit final ArchUnit**

Toutes les règles strictes de section 18 doivent passer.

**T11.6 : Audit final tests**

- Couverture globale > 60%
- Couverture services > 80%
- Aucun test ignoré ou `@Disabled`

**T11.7 : Demo manuelle**

Script de démo : 10 minutes en live, parcours complet de l'API via curl. À pratiquer avant entretien.

### 17.2 Critères d'acceptation Sprint 11

- [ ] `/swagger-ui.html` opérationnel
- [ ] `docker compose up` démarre tout
- [ ] README complet
- [ ] Tous tests OK, ArchUnit OK
- [ ] Démo live testée 2x

---

## 18. Règles ArchUnit complètes

À mettre en place dès Sprint 0 et faire évoluer au fil des sprints.

```java
@AnalyzeClasses(packages = "com.oyko")
class ArchitectureTest {

    // ===== Architecture en couches stricte =====
    
    @ArchTest
    static final ArchRule layered_architecture =
        layeredArchitecture().consideringAllDependencies()
            .layer("Presentation").definedBy("..presentation..")
            .layer("Domain").definedBy("..domain..")
            .layer("Data").definedBy("..data..")
            .layer("Converter").definedBy("..converter..")
            .whereLayer("Presentation").mayNotBeAccessedByAnyLayer()
            .whereLayer("Data").mayOnlyBeAccessedByLayers("Domain", "Converter");

    @ArchTest
    static final ArchRule domain_should_not_depend_on_jpa =
        noClasses().that().resideInAPackage("..domain.entity..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "jakarta.persistence..", "org.springframework.data..");

    @ArchTest
    static final ArchRule domain_should_not_depend_on_web =
        noClasses().that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                "org.springframework.web..", "jakarta.servlet..");

    @ArchTest
    static final ArchRule presentation_should_not_depend_on_data =
        noClasses().that().resideInAPackage("..presentation..")
            .should().dependOnClassesThat().resideInAPackage("..data..");

    // ===== Modules isolés =====
    
    @ArchTest
    static final ArchRule modules_should_not_have_cycles =
        slices().matching("com.oyko.(*)..")
            .should().beFreeOfCycles();

    // ===== Conventions de nommage =====
    
    @ArchTest
    static final ArchRule controllers_naming =
        classes().that().areAnnotatedWith(RestController.class)
            .should().haveSimpleNameEndingWith("Resource")
            .orShould().haveSimpleNameEndingWith("Controller");

    @ArchTest
    static final ArchRule services_naming =
        classes().that().areAnnotatedWith(Service.class)
            .should().haveSimpleNameEndingWith("Service");

    @ArchTest
    static final ArchRule repositories_naming =
        classes().that().areAnnotatedWith(Repository.class)
            .should().haveSimpleNameEndingWith("Repository");

    @ArchTest
    static final ArchRule converters_naming =
        classes().that().resideInAPackage("..converter..")
            .and().areAnnotatedWith(Component.class)
            .should().haveSimpleNameEndingWith("Converter");

    // ===== Conventions de placement =====
    
    @ArchTest
    static final ArchRule controllers_in_rest_package =
        classes().that().areAnnotatedWith(RestController.class)
            .should().resideInAPackage("..presentation.rest..");

    @ArchTest
    static final ArchRule services_in_service_package =
        classes().that().areAnnotatedWith(Service.class)
            .should().resideInAPackage("..domain.service..");

    @ArchTest
    static final ArchRule jpa_models_in_data_model_package =
        classes().that().areAnnotatedWith(Entity.class)
            .should().resideInAPackage("..data.model..");

    // ===== Interdictions =====
    
    @ArchTest
    static final ArchRule no_java_util_date =
        noClasses().should().dependOnClassesThat()
            .haveFullyQualifiedName("java.util.Date")
            .as("Use java.time API instead of java.util.Date");

    @ArchTest
    static final ArchRule no_system_out =
        noClasses().should().callMethod(System.class, "out")
            .as("Use SLF4J logger");

    @ArchTest
    static final ArchRule no_field_injection =
        noFields().should().beAnnotatedWith(
            org.springframework.beans.factory.annotation.Autowired.class)
            .as("Use constructor injection");

    // ===== Transactional uniquement sur services =====
    
    @ArchTest
    static final ArchRule transactional_only_on_services =
        classes().that().areAnnotatedWith(Transactional.class)
            .should().resideInAPackage("..domain.service..");
}
```

---

## 19. Conventions de tests

### 19.1 Pyramide cible

```
        ┌──────────────────────┐
        │   E2E (rares)        │   5%
        ├──────────────────────┤
        │   Intégration        │   25%
        ├──────────────────────┤
        │   Unitaires          │   70%
        └──────────────────────┘
```

### 19.2 Tests unitaires (sans Spring)

- Stack : JUnit 5 + AssertJ + Mockito
- Pas d'`@SpringBootTest`
- Construction des mocks manuelle ou via `@Mock` Mockito
- Rapide (< 100ms par test)

**Quoi tester.**

- Logique métier des services (cas nominal, cas d'erreur, cas limites)
- Converters (round-trip Model ↔ Domain)
- Helpers de calcul (NextOccurrenceCalculator, plus-value, etc.)

**Quoi ne pas tester.**

- Getters/setters
- Constructeurs triviaux
- Code de framework (annotations Spring)

### 19.3 Tests d'intégration (avec Spring)

- Stack : JUnit 5 + Spring Boot Test + Testcontainers + MockMvc ou WebTestClient
- Profil `test`
- PostgreSQL réel via Testcontainers

**Quoi tester.**

- Flow complet d'un endpoint (request → DB → response)
- Authentification et autorisation
- Validation des inputs
- Codes de réponse HTTP
- Persistance effective

### 19.4 Tests d'architecture (ArchUnit)

Voir section 18. À exécuter à chaque build.

### 19.5 Couverture cible

| Type de classe | Cible |
|---|---|
| Service | > 80% |
| Converter | > 90% |
| Helper / calculs | > 90% |
| Controller | > 60% (couvert par tests intégration) |
| Repository | non testé directement |
| Model JPA | non testé |
| DTO | non testé |

### 19.6 Données de test

Créer dans `src/test/resources/` :

- `db/test-data.sql` : fixtures pour les tests d'intégration (un user de test, quelques comptes, etc.)
- `bridge-responses/` : fixtures JSON des réponses Bridge mockées

Loader avec `@Sql("/db/test-data.sql")` sur les classes de test.

---

## 20. Checklist finale entretien

À cocher avant chaque entretien banque.

### 20.1 Démo technique

- [ ] L'app démarre en `./mvnw spring-boot:run` sans erreur
- [ ] PostgreSQL local démarré via `docker compose up -d`
- [ ] Tous les endpoints répondent (parcours curl complet préparé)
- [ ] `/swagger-ui.html` opérationnel et beau
- [ ] `/actuator/health` répond UP

### 20.2 Démo tests

- [ ] `./mvnw test` passe en moins de 2 minutes
- [ ] Au moins 50 tests verts au total
- [ ] Couverture globale visible (rapport JaCoCo généré)

### 20.3 Démo code

- [ ] README à jour, lisible en 2 minutes
- [ ] Structure des packages claire (montrer l'arborescence)
- [ ] Un endpoint complet à montrer ligne par ligne (suggérer `POST /api/v1/transactions` qui touche toutes les couches)
- [ ] Une règle ArchUnit à expliquer
- [ ] Une migration Flyway à montrer

### 20.4 Discours technique

À l'aise sur :

- Architecture en couches : 4 couches presentation/domain/data/converter justifiées
- Choix Java 25 + Spring Boot 4 : justifiés
- JPA + Hibernate : pièges connus (N+1, lazy loading, dirty checking)
- Spring Security + JWT : flow access + refresh
- Soft delete : pourquoi et comment
- Stockage en cents : pourquoi pas float
- ArchUnit : pourquoi et exemples concrets
- Testcontainers vs H2 : pourquoi le vrai PostgreSQL en test
- Idempotence Bridge : index unique conditionnel
- DSP2 / Open Banking : consentement 90 jours, chiffrement tokens
- Multi-provider d'agrégation : pourquoi avoir prévu mock + Bridge,
  pourquoi l'inscription Bridge prod nécessite KYB entreprise, et
  l'historique GoCardless fermé depuis juillet 2025

### 20.5 Réponses préparées

- "Pourquoi pas de microservices ?" → coût opérationnel disproportionné solo, monolithe modulaire pour les bénéfices sans le coût
- "Pourquoi pas d'hexagonal complet ?" → esprit retenu (interface BankAggregatorClient), forme complète écartée vu le scope
- "Pourquoi pas Lombok partout ?" → records suffisent pour 90% des cas, on garde simple
- "Vous avez fait du Kafka ?" → je connais le concept (pub/sub, partitions, brokers), pas pratiqué, c'est ce que je veux apprendre
- "Pourquoi Bridge en sandbox et pas en prod ?" → Production nécessite KYB entreprise non disponible pour un projet personnel. La sandbox utilise les memes endpoints et le meme flow, donc l'intégration technique est démontrable bout-en-bout. Le mode mock permet en plus une démo offline.
- "Pourquoi pas GoCardless / Nordigen ?" → GoCardless Bank Account Data a fermé les nouvelles inscriptions en juillet 2025 (sunsetting du tier gratuit). Cette option était dans mon arbitrage initial mais n'est plus accessible.
- "Comment vous démontrez l'intégration en entretien ?" → J'ai deux modes : mode mock avec données fixtures pour démo offline garantie, et mode Bridge sandbox avec leurs banques de test pour démontrer le vrai flow HTTP. Switch en 1 variable d'environnement.

---

## Conclusion

Ce PRD est un plan d'exécution complet pour livrer un backend Oyko fonctionnel, testé, et présentable en entretien banque.

L'ordre des sprints n'est pas négociable : chaque sprint dépend du précédent (auth → modules CRUD → agrégateurs → bridge).

Les règles de style et d'architecture sont absolues : tout code produit doit les respecter, sinon il sera refusé en review.

Le but n'est pas de produire le backend le plus sophistiqué, mais le backend le plus **défendable** pour un alternant ingénieur.
