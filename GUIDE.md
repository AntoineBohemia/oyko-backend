# Guide Spring Boot 4 + Java 25 pour Oyko (édition 2026)

> Guide complet pour démarrer un backend Java 25 / Spring Boot 4 en 2026, structuré autour des choix techniques d'Oyko.
> Objectif : tu peux ouvrir ce guide, suivre étape par étape, et avoir un backend fonctionnel à la fin.
> Niveau : tu connais le C#/.NET (équivalents indiqués) mais tu découvres Spring.

---

## Sommaire

1. [Setup de l'environnement de travail](#1-setup-de-lenvironnement-de-travail)
2. [Génération du projet initial](#2-génération-du-projet-initial)
3. [Anatomie d'un projet Spring Boot](#3-anatomie-dun-projet-spring-boot)
4. [Concepts fondamentaux Spring](#4-concepts-fondamentaux-spring)
5. [Configuration applicative](#5-configuration-applicative)
6. [Premier module fonctionnel : auth/](#6-premier-module-fonctionnel--auth)
7. [Persistance : JPA + Flyway + Testcontainers](#7-persistance--jpa--flyway--testcontainers)
8. [Sécurité : Spring Security + JWT](#8-sécurité--spring-security--jwt)
9. [Tests](#9-tests)
10. [Intégration externe : Bridge](#10-intégration-externe--bridge)
11. [Observabilité](#11-observabilité)
12. [Containerisation et CI](#12-containerisation-et-ci)
13. [Best practices transverses](#13-best-practices-transverses)
14. [Anti-patterns à éviter](#14-anti-patterns-à-éviter)
15. [Ressources pour aller plus loin](#15-ressources-pour-aller-plus-loin)

---

## 1. Setup de l'environnement de travail

### 1.1 Installation du JDK 25

**Sous Arch Linux** (ton OS principal) :

```bash
# Installer Eclipse Temurin 25 (distribution OpenJDK la plus utilisée)
yay -S jdk25-temurin

# Ou via SDKMAN (recommandé pour gérer plusieurs versions JDK)
curl -s "https://get.sdkman.io" | bash
source "$HOME/.sdkman/bin/sdkman-init.sh"
sdk install java 25-tem
sdk default java 25-tem
```

**Vérification.**

```bash
java -version
# Doit afficher : openjdk version "25"
javac -version
# Doit afficher : javac 25
```

### 1.2 Pourquoi SDKMAN

SDKMAN gère plusieurs versions de JDK comme `nvm` gère Node. Quand tu bosseras sur un projet legacy Java 11 ou Java 17 chez Silogis ou en alternance, tu basculeras en une commande. Essentiel pour un dev Java multi-projets.

```bash
sdk install java 21-tem   # installer Java 21 en plus
sdk use java 21-tem        # basculer sur Java 21 dans la session
```

### 1.3 IDE : IntelliJ IDEA Community

L'IDE de référence pour Java. La version Community est gratuite et suffit pour 95% des besoins.

```bash
yay -S intellij-idea-community-edition
```

Configuration minimale au premier lancement :

- Settings → Build, Execution, Deployment → Build Tools → Maven → activer "Use Maven wrapper"
- Settings → Editor → Code Style → Java → importer le schéma Google Java Style
- Settings → Plugins → installer : Lombok (utile mais pas obligatoire), Database Tools (intégré), .ignore

**Équivalent C#/.NET.** IntelliJ est à Java ce que Rider est à .NET. Les concepts sont identiques (refactor, debug, run configs).

### 1.4 Docker pour les tests

Tu en auras besoin pour Testcontainers (PostgreSQL réel dans les tests d'intégration).

```bash
sudo pacman -S docker docker-compose
sudo systemctl enable --now docker
sudo usermod -aG docker $USER
# Redémarrer la session pour activer le groupe docker
```

### 1.5 Git et conventions de commit

```bash
sudo pacman -S git
git config --global user.name "Antoine Moulin"
git config --global user.email "ton.email@..."
git config --global init.defaultBranch main
```

**Convention de commit recommandée : Conventional Commits.** Format standard, lisible, exploitable pour générer un changelog.

```
feat(auth): add JWT refresh token endpoint
fix(bridge): handle null external_id on transaction import
test(account): cover negative balance edge case
docs(adr): document JPA vs jOOQ decision
refactor(transaction): extract validation to dedicated service
```

Types courants : `feat`, `fix`, `docs`, `test`, `refactor`, `chore`, `style`, `perf`.

---

## 2. Génération du projet initial

### 2.1 Spring Initializr : la bonne approche

**Ne génère JAMAIS un projet Spring Boot à la main.** Utilise Spring Initializr, l'outil officiel.

**URL.** [https://start.spring.io](https://start.spring.io)

**Configuration pour Oyko.**

| Champ        | Valeur                          |
| ------------ | ------------------------------- |
| Project      | Maven                           |
| Language     | Java                            |
| Spring Boot  | 4.0.0 (ou dernière stable)      |
| Group        | `com.oyko`                      |
| Artifact     | `oyko-backend`                  |
| Name         | `oyko-backend`                  |
| Description  | `Oyko personal finance backend` |
| Package name | `com.oyko`                      |
| Packaging    | Jar                             |
| Java         | 25                              |

**Dependencies à cocher.**

- **Spring Web** : pour les REST controllers
- **Spring Data JPA** : pour l'ORM
- **Spring Security** : authentification et autorisation
- **PostgreSQL Driver** : driver JDBC PostgreSQL
- **Flyway Migration** : migrations de schéma
- **Validation** : Jakarta Bean Validation
- **Lombok** (optionnel mais recommandé) : réduire le boilerplate
- **Spring Boot Actuator** : endpoints monitoring
- **Testcontainers** : tests d'intégration
- **Spring Reactive Web** : pour WebClient (appels Bridge)

**Clique sur Generate.** Tu télécharges un zip. Extrais-le dans `~/dev/oyko-backend/`.

### 2.2 Premier lancement

```bash
cd ~/dev/oyko-backend
./mvnw clean install
./mvnw spring-boot:run
```

Si tout est correct, tu vois apparaître le banner Spring Boot et :

```
Tomcat started on port 8080 (http) with context path '/'
Started OykoBackendApplication in 2.341 seconds
```

L'application tourne sur `http://localhost:8080`. Pour l'instant elle ne fait rien (pas de controllers), mais elle existe.

### 2.3 Maven Wrapper : pourquoi `./mvnw` et pas `mvn`

Le Maven Wrapper (`./mvnw` sous Unix, `mvnw.cmd` sous Windows) est un script qui télécharge la version de Maven spécifiée dans `.mvn/wrapper/maven-wrapper.properties`. Avantages :

- Pas besoin d'installer Maven globalement.
- Tous les contributeurs utilisent la même version, builds reproductibles.
- Standard en banque et en open source.

**Toujours utiliser `./mvnw` plutôt que `mvn`.** C'est la convention 2026.

### 2.4 Structure générée par Initializr

```
oyko-backend/
├── .mvn/
│   └── wrapper/                  # Maven Wrapper
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/oyko/
│   │   │       └── OykoBackendApplication.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── static/
│   │       └── templates/
│   └── test/
│       └── java/
│           └── com/oyko/
│               └── OykoBackendApplicationTests.java
├── .gitignore
├── mvnw                          # script Unix
├── mvnw.cmd                      # script Windows
├── pom.xml                       # config Maven
└── HELP.md
```

---

## 3. Anatomie d'un projet Spring Boot

### 3.1 Le `pom.xml` expliqué

`pom.xml` est l'équivalent du `.csproj` en .NET : il décrit le projet, ses dépendances, ses plugins de build.

**Structure type.**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>4.0.0</version>
    </parent>

    <groupId>com.oyko</groupId>
    <artifactId>oyko-backend</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>oyko-backend</name>

    <properties>
        <java.version>25</java.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>
        <!-- ... etc -->
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

**Points à comprendre.**

- `<parent>` : héritage Maven. On hérite de `spring-boot-starter-parent` qui gère toutes les versions Spring Boot pour nous (BOM = Bill of Materials).
- `<groupId>` + `<artifactId>` : identifient le projet de manière unique (équivalent du namespace .NET).
- Les `spring-boot-starter-*` sont des **dépendances cumulatives** : `spring-boot-starter-web` apporte automatiquement Tomcat embarqué, Jackson, Spring MVC, etc.

### 3.2 Le concept de "Starter"

Un starter est une dépendance Maven qui regroupe plusieurs dépendances cohérentes pour une fonctionnalité. Quelques starters courants :

| Starter                          | Apporte                                    |
| -------------------------------- | ------------------------------------------ |
| `spring-boot-starter-web`        | Spring MVC + Tomcat + Jackson              |
| `spring-boot-starter-data-jpa`   | Spring Data JPA + Hibernate + transactions |
| `spring-boot-starter-security`   | Spring Security + filter chain             |
| `spring-boot-starter-validation` | Jakarta Bean Validation                    |
| `spring-boot-starter-test`       | JUnit 5 + Mockito + AssertJ + Spring Test  |
| `spring-boot-starter-actuator`   | Endpoints monitoring (/health, /metrics)   |
| `spring-boot-starter-webflux`    | Spring WebFlux (pour WebClient)            |

**Avantage.** Tu n'as pas à choisir les bonnes versions de 10 librairies, les starters le font pour toi.

### 3.3 La classe principale `OykoBackendApplication`

```java
package com.oyko;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class OykoBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(OykoBackendApplication.class, args);
    }
}
```

L'annotation `@SpringBootApplication` est en réalité un raccourci pour trois annotations :

- `@Configuration` : "cette classe contient de la configuration Spring"
- `@EnableAutoConfiguration` : "active la configuration automatique" (la magie Spring Boot)
- `@ComponentScan` : "scanne ce package et ses sous-packages pour trouver les beans Spring"

**Le point critique.** `@ComponentScan` scanne **le package de la classe** et **tous les sous-packages**. Si ta classe principale est dans `com.oyko`, Spring scanne tout `com.oyko.**`. Donc place ta classe `OykoBackendApplication` au plus haut niveau pour que tous tes modules soient scannés.

### 3.4 Le concept d'auto-configuration

C'est LA force de Spring Boot. Quand tu ajoutes `spring-boot-starter-data-jpa` + le driver PostgreSQL, Spring Boot détecte ces dépendances et configure automatiquement :

- Un `DataSource` connecté à PostgreSQL (avec les credentials du `application.yml`)
- Un `EntityManagerFactory` Hibernate
- Un `TransactionManager`
- Active la création automatique des repositories Spring Data

**Tu n'écris rien.** C'est ça la philosophie "convention over configuration".

**Pour comprendre ce qui est auto-configuré.** Lance avec `--debug` :

```bash
./mvnw spring-boot:run -Dspring-boot.run.arguments="--debug"
```

Tu verras la liste complète des auto-configurations actives et inactives.

---

## 4. Concepts fondamentaux Spring

### 4.1 Inversion of Control et Dependency Injection

**Le concept.** Au lieu que ton code crée les objets dont il a besoin (`new UserService()`), c'est Spring qui les crée pour toi et te les "injecte". Tu déclares "j'ai besoin d'un UserService", Spring te le fournit.

**Équivalent .NET.** C'est exactement le même principe que `services.AddScoped<IUserService, UserService>()` dans `Program.cs` + injection par constructeur dans tes controllers.

**Comment ça marche en Spring.**

```java
@Service                          // "fais de cette classe un bean Spring"
public class UserService {
    public User findById(UUID id) { ... }
}

@RestController
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) {  // injection par constructeur
        this.userService = userService;
    }
}
```

Au démarrage, Spring :

1. Détecte que `UserService` est un bean (à cause de `@Service`).
2. Instancie un `UserService` et le garde dans son "contexte" (l'IoC container).
3. Détecte que `UserController` a besoin d'un `UserService` dans son constructeur.
4. Lui passe l'instance qu'il a créée.

### 4.2 Les annotations de stéréotype

Quatre annotations équivalentes pour "marquer une classe comme bean Spring" :

| Annotation                        | Sémantique                                                                 |
| --------------------------------- | -------------------------------------------------------------------------- |
| `@Component`                      | Bean Spring générique                                                      |
| `@Service`                        | Bean de la couche métier                                                   |
| `@Repository`                     | Bean de la couche persistance (ajoute aussi la gestion des exceptions JPA) |
| `@Controller` / `@RestController` | Bean de la couche présentation                                             |

Techniquement, `@Service`, `@Repository`, `@Controller` héritent de `@Component`. Mais sémantiquement, **utilise la bonne annotation pour la bonne couche**. C'est de la documentation par le code.

### 4.3 Injection par constructeur vs `@Autowired` sur champ

**Pratique 2026 : toujours injection par constructeur, jamais sur champ.**

```java
// BON : injection par constructeur
@Service
public class UserService {
    private final UserRepository repo;
    private final PasswordEncoder encoder;

    public UserService(UserRepository repo, PasswordEncoder encoder) {
        this.repo = repo;
        this.encoder = encoder;
    }
}

// MAUVAIS : injection sur champ (vu dans des tutos anciens)
@Service
public class UserService {
    @Autowired
    private UserRepository repo;

    @Autowired
    private PasswordEncoder encoder;
}
```

**Pourquoi ?**

- L'injection par constructeur permet de marquer les champs `final` (immutables).
- Elle rend les dépendances explicites dans la signature.
- Elle facilite les tests (tu instancies à la main avec des mocks).
- Elle évite les bugs de cycles de dépendances.

**Bonus.** Depuis Spring 4.3, l'annotation `@Autowired` sur le constructeur est implicite si le constructeur est unique. Donc le code "BON" ci-dessus est complet sans aucune annotation sur le constructeur.

### 4.4 Cycle de vie des beans

Tous les beans Spring sont **singleton par défaut**. Un seul instance par contexte Spring. Si tu déclares `UserService` quelque part et que 10 controllers en ont besoin, tous reçoivent la même instance.

**Conséquence cruciale.** Tes beans Spring doivent être **stateless** (sans état). N'ajoute jamais un champ instance qui change selon la requête. Pour les données de requête, passe-les en paramètres.

Autres scopes (rarement utilisés) :

- `@Scope("prototype")` : nouvelle instance à chaque injection
- `@Scope("request")` : une instance par requête HTTP

### 4.5 Le contexte Spring

Le "contexte" Spring (`ApplicationContext`) est le container qui contient tous tes beans. Au démarrage, Spring le construit en :

1. Scannant les packages pour trouver les classes annotées.
2. Instanciant chaque bean.
3. Résolvant les dépendances (qui a besoin de qui).
4. Appelant `@PostConstruct` sur chaque bean si présent.

Une fois démarré, le contexte est immuable. Les beans vivent jusqu'à l'arrêt de l'application.

---

## 5. Configuration applicative

### 5.1 application.yml vs application.properties

Les deux fonctionnent. **Préfère YAML** pour les hiérarchies complexes : c'est plus lisible.

Renomme `application.properties` en `application.yml`.

### 5.2 Structure recommandée pour Oyko

```yaml
# src/main/resources/application.yml

spring:
  application:
    name: oyko-backend
  profiles:
    active: ${SPRING_PROFILES_ACTIVE:dev}

  datasource:
    url: ${DATABASE_URL:jdbc:postgresql://localhost:5432/oyko}
    username: ${DATABASE_USER:oyko}
    password: ${DATABASE_PASSWORD:oyko}
    driver-class-name: org.postgresql.Driver

  jpa:
    hibernate:
      ddl-auto: validate # NE JAMAIS mettre "update" ou "create" en prod
    show-sql: false
    properties:
      hibernate:
        format_sql: true
        jdbc:
          batch_size: 20

  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true

server:
  port: ${SERVER_PORT:8080}
  error:
    include-message: never # ne pas exposer les messages d'erreur internes
    include-stacktrace: never

logging:
  level:
    root: INFO
    com.oyko: DEBUG
    org.hibernate.SQL: DEBUG # pour voir les SQL en dev
    org.hibernate.orm.jdbc.bind: TRACE # pour voir les paramètres SQL

management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      show-details: when-authorized

oyko:
  jwt:
    secret: ${JWT_SECRET:CHANGE_ME_IN_PROD_USE_LONG_RANDOM_STRING}
    access-token-validity-minutes: 15
    refresh-token-validity-days: 7
  bridge:
    base-url: ${BRIDGE_BASE_URL:https://api.bridgeapi.io/v3}
    client-id: ${BRIDGE_CLIENT_ID}
    client-secret: ${BRIDGE_CLIENT_SECRET}
```

### 5.3 Profils Spring

Les profils permettent d'avoir des configurations différentes selon l'environnement (dev, test, prod).

**Structure recommandée.**

```
src/main/resources/
├── application.yml             # config commune à tous les profils
├── application-dev.yml         # config dev
├── application-test.yml        # config tests
└── application-prod.yml        # config prod
```

**application-dev.yml.**

```yaml
spring:
  jpa:
    show-sql: true
    hibernate:
      ddl-auto: validate

logging:
  level:
    com.oyko: DEBUG
```

**application-prod.yml.**

```yaml
spring:
  jpa:
    show-sql: false
    hibernate:
      ddl-auto: validate

logging:
  level:
    root: WARN
    com.oyko: INFO

server:
  error:
    include-message: never
    include-stacktrace: never
```

**Activation du profil.**

```bash
# Via variable d'environnement
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run

# Via paramètre Maven
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### 5.4 Externalisation des secrets

**Règle absolue.** Aucun secret en clair dans `application.yml` versionné en Git.

Utilise les variables d'environnement avec syntaxe `${VAR:default}` :

```yaml
spring:
  datasource:
    password: ${DATABASE_PASSWORD} # pas de default = erreur si absente
```

**En dev.** Crée un fichier `.env` à la racine (gitignoré) et charge-le avec un plugin IDE ou un script :

```bash
# .env (gitignoré)
DATABASE_PASSWORD=oyko-dev
JWT_SECRET=local-dev-secret-not-secure
BRIDGE_CLIENT_ID=ton-client-id
BRIDGE_CLIENT_SECRET=ton-client-secret
```

Dans `.gitignore` :

```
.env
.env.local
```

### 5.5 Configuration typée avec @ConfigurationProperties

**Pattern recommandé.** Au lieu d'injecter les valeurs une par une avec `@Value`, crée une classe de configuration typée.

```java
package com.oyko.shared.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

@ConfigurationProperties(prefix = "oyko.jwt")
@Validated
public record JwtProperties(
    @NotBlank String secret,
    @Positive long accessTokenValidityMinutes,
    @Positive long refreshTokenValidityDays
) {}
```

```java
// Dans la classe principale
@SpringBootApplication
@ConfigurationPropertiesScan
public class OykoBackendApplication { ... }
```

Usage :

```java
@Service
public class JwtService {
    private final JwtProperties properties;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
    }

    // properties.secret(), properties.accessTokenValidityMinutes()...
}
```

**Avantages.**

- Validation au démarrage : si le secret est absent, l'app ne démarre pas.
- Type-safety : tu ne peux pas confondre `String` et `long`.
- Documentation centralisée.
- Refactor-safe : un changement de nom est détecté à la compilation.

---

## 6. Premier module fonctionnel : auth/

On va construire le module `auth` complet, depuis l'arborescence jusqu'aux endpoints, en suivant ta structure 4 couches.

### 6.1 Création de l'arborescence

```bash
cd src/main/java/com/oyko
mkdir -p auth/{presentation/{api/{request,response},rest},domain/{service,entity},data/{model,repository},converter}
```

Tu obtiens :

```
src/main/java/com/oyko/auth/
├── presentation/
│   ├── api/
│   │   ├── request/
│   │   └── response/
│   └── rest/
├── domain/
│   ├── service/
│   └── entity/
├── data/
│   ├── model/
│   └── repository/
└── converter/
```

### 6.2 L'entité domaine : `User.java`

POJO pur, **aucune dépendance JPA**.

```java
// src/main/java/com/oyko/auth/domain/entity/User.java
package com.oyko.auth.domain.entity;

import java.time.Instant;
import java.util.UUID;

public class User {
    private final UUID id;
    private final String email;
    private final String passwordHash;
    private final Instant createdAt;
    private final Instant updatedAt;

    public User(UUID id, String email, String passwordHash,
                Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static User newUser(String email, String passwordHash) {
        Instant now = Instant.now();
        return new User(UUID.randomUUID(), email, passwordHash, now, now);
    }

    // Getters
    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
```

**À noter.**

- `final` partout : immutabilité, sécurité, thread-safe.
- Factory method `newUser` : crée un User valide avec un nouvel UUID et timestamp.
- Aucun import `jakarta.persistence`, aucune annotation JPA.

**Avec records (Java 14+, recommandé pour les value objects).**

```java
public record User(
    UUID id,
    String email,
    String passwordHash,
    Instant createdAt,
    Instant updatedAt
) {
    public static User newUser(String email, String passwordHash) {
        Instant now = Instant.now();
        return new User(UUID.randomUUID(), email, passwordHash, now, now);
    }
}
```

Plus court, immutable par défaut, equals/hashCode/toString auto-générés. **Utilise les records pour les objets simples.**

### 6.3 Le modèle JPA : `UserModel.java`

Ici on a toutes les annotations Hibernate.

```java
// src/main/java/com/oyko/auth/data/model/UserModel.java
package com.oyko.auth.data.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "users")
public class UserModel {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "email", nullable = false, unique = true, length = 320)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    // JPA exige un constructeur sans args
    protected UserModel() {}

    public UserModel(UUID id, String email, String passwordHash,
                     Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getters et setters
    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setEmail(String email) { this.email = email; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
```

**Best practices.**

- `length = 320` pour l'email : RFC 5321 fixe la limite à 320 caractères.
- `length = 60` pour bcrypt : un hash bcrypt fait toujours exactement 60 caractères.
- `updatable = false` sur `created_at` : on ne peut pas modifier la date de création.
- Pas de setter sur `id` ni `createdAt` : immuables après création.

### 6.4 Le repository : `UserRepository.java`

Une simple interface Spring Data.

```java
// src/main/java/com/oyko/auth/data/repository/UserRepository.java
package com.oyko.auth.data.repository;

import com.oyko.auth.data.model.UserModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<UserModel, UUID> {
    Optional<UserModel> findByEmail(String email);
    boolean existsByEmail(String email);
}
```

**Magie Spring Data.**

- Tu écris zéro implémentation.
- Spring Data génère le SQL à partir du nom des méthodes.
- `findByEmail` → `SELECT * FROM users WHERE email = ?`
- `existsByEmail` → `SELECT COUNT(*) > 0 FROM users WHERE email = ?`

### 6.5 Le converter : `UserConverter.java`

Bridge entre Entity (domaine) et Model (JPA).

```java
// src/main/java/com/oyko/auth/converter/UserConverter.java
package com.oyko.auth.converter;

import com.oyko.auth.data.model.UserModel;
import com.oyko.auth.domain.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserConverter {

    public User toDomain(UserModel model) {
        return new User(
            model.getId(),
            model.getEmail(),
            model.getPasswordHash(),
            model.getCreatedAt(),
            model.getUpdatedAt()
        );
    }

    public UserModel toModel(User user) {
        return new UserModel(
            user.id(),
            user.email(),
            user.passwordHash(),
            user.createdAt(),
            user.updatedAt()
        );
    }
}
```

**Pour aller plus loin.** En cas de mapping complexe, utilise **MapStruct** : génère le code de mapping à la compilation. Pour l'instant, mapping à la main suffit.

### 6.6 Les DTO : `RegisterRequest.java`, `UserResponse.java`, etc.

```java
// src/main/java/com/oyko/auth/presentation/api/request/RegisterRequest.java
package com.oyko.auth.presentation.api.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank @Email String email,
    @NotBlank @Size(min = 12, max = 128) String password
) {}
```

```java
// src/main/java/com/oyko/auth/presentation/api/response/UserResponse.java
package com.oyko.auth.presentation.api.response;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
    UUID id,
    String email,
    Instant createdAt
) {}
```

**Pourquoi des DTO séparés des entités ?**

- L'entité contient des champs sensibles (passwordHash) qu'on ne veut JAMAIS exposer.
- Les DTO valident les contraintes d'entrée (`@Email`, `@Size`).
- Les DTO découplent l'API publique des changements internes du modèle.

### 6.7 Le service : `AuthService.java`

```java
// src/main/java/com/oyko/auth/domain/service/AuthService.java
package com.oyko.auth.domain.service;

import com.oyko.auth.converter.UserConverter;
import com.oyko.auth.data.repository.UserRepository;
import com.oyko.auth.domain.entity.User;
import com.oyko.shared.exception.BusinessException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final UserConverter converter;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository,
                       UserConverter converter,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.converter = converter;
        this.passwordEncoder = passwordEncoder;
    }

    public User register(String email, String rawPassword) {
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("EMAIL_ALREADY_EXISTS",
                "An account already exists for this email");
        }

        String passwordHash = passwordEncoder.encode(rawPassword);
        User user = User.newUser(email, passwordHash);

        userRepository.save(converter.toModel(user));
        return user;
    }

    @Transactional(readOnly = true)
    public User findByEmail(String email) {
        return userRepository.findByEmail(email)
            .map(converter::toDomain)
            .orElseThrow(() -> new BusinessException("USER_NOT_FOUND",
                "No user found for this email"));
    }
}
```

**Points clés.**

- `@Transactional` au niveau classe : toutes les méthodes sont transactionnelles par défaut.
- `@Transactional(readOnly = true)` sur les méthodes de lecture pure : optimisation Hibernate.
- Vérification d'existence avant insertion (sécurité contre les doublons).
- Hash du mot de passe avant stockage (jamais stocker en clair).

### 6.8 Le controller : `AuthResource.java`

```java
// src/main/java/com/oyko/auth/presentation/rest/AuthResource.java
package com.oyko.auth.presentation.rest;

import com.oyko.auth.domain.entity.User;
import com.oyko.auth.domain.service.AuthService;
import com.oyko.auth.presentation.api.request.RegisterRequest;
import com.oyko.auth.presentation.api.response.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthResource {

    private final AuthService authService;

    public AuthResource(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        User user = authService.register(request.email(), request.password());
        return new UserResponse(user.id(), user.email(), user.createdAt());
    }
}
```

**Annotations clés.**

- `@RestController` : combine `@Controller` + `@ResponseBody`. Toutes les méthodes retournent du JSON.
- `@RequestMapping("/api/v1/auth")` : préfixe pour tous les endpoints.
- `@PostMapping("/register")` : route POST `/api/v1/auth/register`.
- `@RequestBody` : désérialise le JSON entrant en objet Java.
- `@Valid` : déclenche la validation Bean Validation sur l'objet.
- `@ResponseStatus(HttpStatus.CREATED)` : retourne 201 au lieu de 200.

### 6.9 Test du endpoint

Démarre l'app et teste avec curl :

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email": "test@oyko.space", "password": "MotDePasse12345"}'
```

Tu devrais avoir :

```json
{
  "id": "8f4e2c1a-...",
  "email": "test@oyko.space",
  "createdAt": "2026-05-13T..."
}
```

---

## 7. Persistance : JPA + Flyway + Testcontainers

### 7.1 Configuration Flyway

Flyway gère les migrations de schéma. Les fichiers SQL versionnés s'appliquent dans l'ordre au démarrage.

**Création de la première migration.**

```bash
mkdir -p src/main/resources/db/migration
```

```sql
-- src/main/resources/db/migration/V1__create_users_table.sql

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(320) NOT NULL UNIQUE,
    password_hash VARCHAR(60) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_users_email ON users(email);
```

**Conventions de nommage Flyway.**

- `V1__description.sql` (deux underscores entre numéro et description)
- Numéros séquentiels (V1, V2, V3...) ou timestamp (V20260513120000)
- Une fois appliquée en prod, **jamais modifier** une migration. Crée une nouvelle migration.

### 7.2 Configuration du DataSource

Déjà fait dans `application.yml` à la section 5.2. Vérifie que tu as bien PostgreSQL qui tourne :

```bash
# Démarrer PostgreSQL via Docker pour le dev
docker run --name oyko-postgres \
  -e POSTGRES_USER=oyko \
  -e POSTGRES_PASSWORD=oyko \
  -e POSTGRES_DB=oyko \
  -p 5432:5432 \
  -d postgres:16
```

Au démarrage de Spring Boot, Flyway applique automatiquement la migration V1.

### 7.3 Stratégie ddl-auto en production

| Valeur        | Effet                                           | Quand l'utiliser               |
| ------------- | ----------------------------------------------- | ------------------------------ |
| `none`        | Aucune action                                   | Très conservatif, manuel total |
| `validate`    | Vérifie que le schéma DB correspond aux entités | **PROD recommandé**            |
| `update`      | Modifie le schéma pour matcher les entités      | Dev rapide, **JAMAIS en prod** |
| `create`      | Supprime puis recrée tout au démarrage          | Tests seulement                |
| `create-drop` | Crée au démarrage, supprime à l'arrêt           | Tests seulement                |

**Règle absolue.** En prod, c'est **toujours `validate`**, jamais `update`. Le schéma évolue via Flyway uniquement.

### 7.4 Testcontainers pour les tests d'intégration

**Le problème.** En test, tu ne veux pas dépendre d'un PostgreSQL local installé. Tu veux un PostgreSQL éphémère démarré pour les tests.

**Solution.** Testcontainers démarre un container Docker au lancement des tests.

**Configuration.** Ajoute dans `application-test.yml` :

```yaml
spring:
  datasource:
    url: jdbc:tc:postgresql:16:///oyko_test
    driver-class-name: org.testcontainers.jdbc.ContainerDatabaseDriver
  jpa:
    hibernate:
      ddl-auto: validate
  flyway:
    enabled: true
```

L'URL spéciale `jdbc:tc:postgresql:16:///oyko_test` indique à Testcontainers de démarrer un PostgreSQL 16 automatiquement.

**Premier test d'intégration.**

```java
// src/test/java/com/oyko/auth/AuthServiceIntegrationTest.java
package com.oyko.auth;

import com.oyko.auth.domain.entity.User;
import com.oyko.auth.domain.service.AuthService;
import com.oyko.shared.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class AuthServiceIntegrationTest {

    @Autowired
    private AuthService authService;

    @Test
    void shouldRegisterNewUser() {
        User user = authService.register("alice@oyko.space", "VeryStrongPwd123");

        assertThat(user.id()).isNotNull();
        assertThat(user.email()).isEqualTo("alice@oyko.space");
        assertThat(user.passwordHash()).isNotEqualTo("VeryStrongPwd123");  // hashed
    }

    @Test
    void shouldRejectDuplicateEmail() {
        authService.register("bob@oyko.space", "VeryStrongPwd123");

        assertThatThrownBy(() -> authService.register("bob@oyko.space", "Other"))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("EMAIL_ALREADY_EXISTS");
    }
}
```

**Démarrer les tests.**

```bash
./mvnw test
```

Au premier lancement, Docker télécharge l'image PostgreSQL, ça peut prendre quelques minutes. Lancement suivants : instantané.

### 7.5 Éviter les pièges JPA classiques

**Piège 1 : N+1 queries.**

```java
// BUG : N+1 queries
@Transactional(readOnly = true)
public List<UserResponse> listUsersWithAccounts() {
    List<UserModel> users = userRepository.findAll();
    return users.stream()
        .map(u -> new UserResponse(
            u.getId(),
            u.getEmail(),
            u.getAccounts().size()  // déclenche un SELECT par user
        ))
        .toList();
}
```

Si tu as 100 users, ça fait 101 requêtes SQL : 1 pour les users + 100 pour leurs accounts.

**Solution : fetch join explicite.**

```java
@Query("SELECT u FROM UserModel u LEFT JOIN FETCH u.accounts")
List<UserModel> findAllWithAccounts();
```

Une seule requête SQL avec JOIN.

**Piège 2 : LazyInitializationException.**

Si tu accèdes à une relation lazy hors transaction :

```java
@Transactional(readOnly = true)
public UserModel findUser(UUID id) {
    return userRepository.findById(id).orElseThrow();
}

// Plus tard, en dehors de la transaction
User user = userService.findUser(id);
user.getAccounts();  // BOOM : LazyInitializationException
```

**Solutions.**

- Charger explicitement dans la transaction (`fetch join`).
- Convertir en DTO/Entity domaine avant de sortir de la transaction (recommandé).

**Piège 3 : oublier `@Transactional`.**

Sans `@Transactional`, chaque opération Hibernate ouvre et ferme sa propre session. Conséquences : performance dégradée, dirty checking inactif, lazy loading impossible.

**Règle.** Toujours `@Transactional` sur les méthodes de service qui touchent à la DB.

---

## 8. Sécurité : Spring Security + JWT

### 8.1 Vue d'ensemble du flow JWT

```
1. POST /auth/login (email + password)
        ↓
2. Backend vérifie credentials, génère access_token (15min) + refresh_token (7j)
        ↓
3. Backend retourne les tokens
        ↓
4. Front stocke les tokens (localStorage ou httpOnly cookie)
        ↓
5. Front envoie chaque requête avec header "Authorization: Bearer <access_token>"
        ↓
6. Backend valide le JWT, extrait le user id, exécute la requête
        ↓
7. Si access_token expiré : POST /auth/refresh avec refresh_token
        ↓
8. Backend retourne un nouveau couple access_token + refresh_token
```

### 8.2 Dépendances supplémentaires

Ajoute dans `pom.xml` :

```xml
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.6</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.12.6</version>
    <scope>runtime</scope>
</dependency>
```

### 8.3 Configuration Spring Security

```java
// src/main/java/com/oyko/shared/security/SecurityConfig.java
package com.oyko.shared.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
            .csrf(csrf -> csrf.disable())  // pas besoin pour API stateless JWT
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/refresh").permitAll()
                .requestMatchers("/actuator/health", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);  // workload factor 12 = sécurisé 2026
    }
}
```

### 8.4 Service de gestion des JWT

```java
// src/main/java/com/oyko/auth/domain/service/JwtService.java
package com.oyko.auth.domain.service;

import com.oyko.shared.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long accessTokenValidityMs;

    public JwtService(JwtProperties properties) {
        this.signingKey = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.accessTokenValidityMs = properties.accessTokenValidityMinutes() * 60 * 1000;
    }

    public String generateAccessToken(UUID userId, String email) {
        Instant now = Instant.now();
        return Jwts.builder()
            .subject(userId.toString())
            .claim("email", email)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusMillis(accessTokenValidityMs)))
            .signWith(signingKey)
            .compact();
    }

    public UUID extractUserId(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(signingKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
        return UUID.fromString(claims.getSubject());
    }

    public boolean isValid(String token) {
        try {
            Jwts.parser().verifyWith(signingKey).build().parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
```

### 8.5 Filter d'authentification

```java
// src/main/java/com/oyko/shared/security/JwtAuthenticationFilter.java
package com.oyko.shared.security;

import com.oyko.auth.domain.service.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws IOException, jakarta.servlet.ServletException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);

            if (jwtService.isValid(token)) {
                UUID userId = jwtService.extractUserId(token);

                var auth = new UsernamePasswordAuthenticationToken(
                    userId, null, List.of());
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }

        chain.doFilter(request, response);
    }
}
```

### 8.6 Récupérer l'utilisateur connecté dans un controller

```java
@GetMapping("/me")
public UserResponse getCurrentUser(@AuthenticationPrincipal UUID userId) {
    User user = authService.findById(userId);
    return new UserResponse(user.id(), user.email(), user.createdAt());
}
```

L'annotation `@AuthenticationPrincipal` extrait le user id du contexte de sécurité Spring.

---

## 9. Tests

### 9.1 La pyramide de tests

```
        /\
       /  \      E2E (rares, lents)
      /----\
     /      \    Tests d'intégration (Testcontainers)
    /--------\
   /          \  Tests unitaires (rapides, nombreux)
  /------------\
```

**Cible 2026 :**

- 80% tests unitaires (sans Spring)
- 15% tests d'intégration (avec Spring + Testcontainers)
- 5% tests E2E (rare, pour parcours critiques)

### 9.2 Tests unitaires : pas de Spring

```java
// src/test/java/com/oyko/auth/domain/service/AuthServiceUnitTest.java
package com.oyko.auth.domain.service;

import com.oyko.auth.converter.UserConverter;
import com.oyko.auth.data.repository.UserRepository;
import com.oyko.shared.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceUnitTest {

    private UserRepository userRepository;
    private UserConverter converter;
    private PasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        converter = new UserConverter();
        passwordEncoder = mock(PasswordEncoder.class);
        authService = new AuthService(userRepository, converter, passwordEncoder);
    }

    @Test
    void shouldRejectExistingEmail() {
        when(userRepository.existsByEmail("alice@oyko.space")).thenReturn(true);

        assertThatThrownBy(() -> authService.register("alice@oyko.space", "pwd"))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("EMAIL_ALREADY_EXISTS");

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldHashPasswordBeforeStoring() {
        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(passwordEncoder.encode("rawPassword")).thenReturn("hashedPassword");

        authService.register("alice@oyko.space", "rawPassword");

        verify(passwordEncoder).encode("rawPassword");
    }
}
```

**Points clés.**

- Pas d'annotation Spring.
- Mocks construits à la main avec Mockito.
- Test ultra-rapide (millisecondes).
- Pas de DB, pas de réseau.

### 9.3 Tests d'architecture avec ArchUnit

Ajoute la dépendance :

```xml
<dependency>
    <groupId>com.tngtech.archunit</groupId>
    <artifactId>archunit-junit5</artifactId>
    <version>1.3.0</version>
    <scope>test</scope>
</dependency>
```

```java
// src/test/java/com/oyko/architecture/OykoArchitectureTest.java
package com.oyko.architecture;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;
import static com.tngtech.archunit.library.Architectures.layeredArchitecture;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

@AnalyzeClasses(packages = "com.oyko")
class OykoArchitectureTest {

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
    static final ArchRule no_cycles_between_modules =
        slices().matching("com.oyko.(*)..")
            .should().beFreeOfCycles();

    @ArchTest
    static final ArchRule services_should_be_named_service =
        classes().that().areAnnotatedWith(org.springframework.stereotype.Service.class)
            .should().haveSimpleNameEndingWith("Service");

    @ArchTest
    static final ArchRule no_java_util_date =
        noClasses().should().dependOnClassesThat()
            .haveFullyQualifiedName("java.util.Date")
            .as("Use java.time API");
}
```

Au prochain `./mvnw test`, ArchUnit valide ces règles.

---

## 10. Intégration externe : Bridge

### 10.1 Interface BankAggregatorClient

```java
// src/main/java/com/oyko/bridge/domain/service/BankAggregatorClient.java
package com.oyko.bridge.domain.service;

import com.oyko.bridge.domain.entity.BankAccount;
import com.oyko.bridge.domain.entity.BankTransaction;

import java.time.LocalDate;
import java.util.List;

public interface BankAggregatorClient {
    List<BankTransaction> fetchTransactions(String accountId, LocalDate since);
    BankAccount fetchAccount(String accountId);
    String createConnectionLink(String userId, String callbackUrl);
}
```

### 10.2 Implémentation Bridge avec WebClient

```java
// src/main/java/com/oyko/bridge/data/client/BridgeHttpClient.java
package com.oyko.bridge.data.client;

import com.oyko.bridge.domain.entity.BankTransaction;
import com.oyko.bridge.domain.service.BankAggregatorClient;
import com.oyko.shared.config.BridgeProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDate;
import java.time.Duration;
import java.util.List;

@Component
public class BridgeHttpClient implements BankAggregatorClient {

    private final WebClient webClient;

    public BridgeHttpClient(BridgeProperties properties) {
        this.webClient = WebClient.builder()
            .baseUrl(properties.baseUrl())
            .defaultHeader("Client-Id", properties.clientId())
            .defaultHeader("Client-Secret", properties.clientSecret())
            .defaultHeader("Bankin-Version", "2021-06-01")
            .build();
    }

    @Override
    public List<BankTransaction> fetchTransactions(String accountId, LocalDate since) {
        return webClient.get()
            .uri("/aggregation/accounts/{accountId}/transactions?since={since}",
                 accountId, since.toString())
            .retrieve()
            .bodyToFlux(BankTransaction.class)
            .timeout(Duration.ofSeconds(10))
            .collectList()
            .block();
    }

    // ...
}
```

### 10.3 Configuration WebClient avec retry

Pour résilience face aux échecs Bridge :

```java
import reactor.util.retry.Retry;

public List<BankTransaction> fetchTransactions(String accountId, LocalDate since) {
    return webClient.get()
        .uri(...)
        .retrieve()
        .bodyToFlux(BankTransaction.class)
        .timeout(Duration.ofSeconds(10))
        .retryWhen(Retry.backoff(3, Duration.ofMillis(500))
            .filter(throwable -> throwable instanceof TimeoutException))
        .collectList()
        .block();
}
```

3 tentatives avec backoff exponentiel.

---

## 11. Observabilité

### 11.1 Logs structurés

Ajoute dans `pom.xml` :

```xml
<dependency>
    <groupId>net.logstash.logback</groupId>
    <artifactId>logstash-logback-encoder</artifactId>
    <version>7.4</version>
</dependency>
```

Crée `src/main/resources/logback-spring.xml` :

```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>
    <springProfile name="dev">
        <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
            <encoder>
                <pattern>%d{HH:mm:ss.SSS} %-5level [%thread] %logger{36} - %msg%n</pattern>
            </encoder>
        </appender>

        <root level="INFO">
            <appender-ref ref="CONSOLE" />
        </root>
    </springProfile>

    <springProfile name="prod">
        <appender name="JSON" class="ch.qos.logback.core.ConsoleAppender">
            <encoder class="net.logstash.logback.encoder.LogstashEncoder">
                <includeMdcKeyName>userId</includeMdcKeyName>
                <includeMdcKeyName>requestId</includeMdcKeyName>
            </encoder>
        </appender>

        <root level="INFO">
            <appender-ref ref="JSON" />
        </root>
    </springProfile>
</configuration>
```

En dev : logs lisibles humain.  
En prod : logs JSON exploitables par ELK/Datadog.

### 11.2 Métriques Prometheus

Avec Spring Boot Actuator déjà inclus, ajoute Micrometer Prometheus :

```xml
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

L'endpoint `/actuator/prometheus` expose automatiquement toutes les métriques applicatives.

### 11.3 Custom metrics

```java
@Service
public class TransactionImportService {

    private final Counter transactionsImportedCounter;
    private final Timer importDurationTimer;

    public TransactionImportService(MeterRegistry registry) {
        this.transactionsImportedCounter = Counter.builder("oyko.transactions.imported")
            .description("Total transactions imported from Bridge")
            .register(registry);
        this.importDurationTimer = Timer.builder("oyko.bridge.import.duration")
            .description("Duration of Bridge transaction import")
            .register(registry);
    }

    public void importTransactions(...) {
        importDurationTimer.record(() -> {
            // ... logique
            transactionsImportedCounter.increment(count);
        });
    }
}
```

---

## 12. Containerisation et CI

### 12.1 Dockerfile multi-stage

```dockerfile
# Dockerfile
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw dependency:go-offline -B
COPY src ./src
RUN ./mvnw clean package -DskipTests -B

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/oyko-backend-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
```

**Pourquoi multi-stage.** L'image finale ne contient que le JRE et le JAR. Pas Maven, pas les sources, pas le JDK complet. Plus petite, moins de surface d'attaque.

### 12.2 docker-compose pour le dev local

```yaml
# docker-compose.yml
version: "3.9"
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_USER: oyko
      POSTGRES_PASSWORD: oyko
      POSTGRES_DB: oyko
    ports:
      - "5432:5432"
    volumes:
      - oyko-pgdata:/var/lib/postgresql/data

volumes:
  oyko-pgdata:
```

Démarrage : `docker compose up -d`

### 12.3 GitHub Actions CI

```yaml
# .github/workflows/ci.yml
name: CI

on:
  push:
    branches: [main, develop]
  pull_request:
    branches: [main]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4

      - name: Set up JDK 25
        uses: actions/setup-java@v4
        with:
          java-version: "25"
          distribution: "temurin"
          cache: "maven"

      - name: Build and test
        run: ./mvnw clean verify

      - name: Upload test results
        if: always()
        uses: actions/upload-artifact@v4
        with:
          name: test-results
          path: target/surefire-reports/
```

---

## 13. Best practices transverses

### 13.1 Naming conventions

- **Packages** : `com.oyko.auth.domain.service` (tout en minuscule, structure feature-first)
- **Classes** : `UserService`, `RegisterRequest`, `AuthResource` (PascalCase)
- **Méthodes** : `findByEmail()`, `register()` (camelCase)
- **Constantes** : `MAX_RETRY_COUNT` (SCREAMING_SNAKE_CASE)
- **DTO** : suffixe explicite `Request`, `Response`, `Dto`
- **Entité domaine** : nom métier nu : `User`, `Account`, `Transaction`
- **Modèle JPA** : suffixe `Model` ou `Entity` : `UserModel`, `AccountModel`

### 13.2 Immutabilité

Privilégie les records et les classes immuables (champs `final`). Plus simple à raisonner, thread-safe, anti-bug.

### 13.3 Optional pour les retours nullable

Au lieu de retourner `null`, retourne `Optional<T>` :

```java
Optional<User> findByEmail(String email);
```

Le client est forcé de gérer l'absence explicitement :

```java
User user = userService.findByEmail("x@y.com")
    .orElseThrow(() -> new UserNotFoundException());
```

### 13.4 Logging avec parameters, pas avec concatenation

```java
// MAUVAIS
log.info("User " + userId + " logged in at " + timestamp);

// BON
log.info("User {} logged in at {}", userId, timestamp);
```

Le format à template ne construit la string que si le niveau de log est actif (lazy evaluation).

### 13.5 Gestion des exceptions

Crée une hiérarchie d'exceptions métier :

```java
public class BusinessException extends RuntimeException {
    private final String code;

    public BusinessException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() { return code; }
}
```

Un `@ControllerAdvice` global pour les transformer en Problem Details :

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ProblemDetail handleBusiness(BusinessException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        pd.setTitle(ex.getCode());
        pd.setDetail(ex.getMessage());
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        pd.setTitle("VALIDATION_ERROR");
        pd.setDetail(ex.getBindingResult().getAllErrors().stream()
            .map(e -> e.getDefaultMessage())
            .collect(Collectors.joining(", ")));
        return pd;
    }
}
```

### 13.6 Transactions

- `@Transactional` au niveau service, jamais au niveau controller.
- `@Transactional(readOnly = true)` pour les lectures pures (optimisation Hibernate).
- Ne JAMAIS appeler `@Transactional` sur une méthode `private` (Spring proxy ne marche pas).
- Une méthode `@Transactional` qui en appelle une autre `@Transactional` de la même classe ne déclenche pas une nouvelle transaction (limite des proxies Spring).

### 13.7 Performance JPA

- Toujours utiliser `fetch join` pour les relations chargées ensemble.
- Préférer les projections DTO sur les requêtes lourdes :

```java
@Query("SELECT new com.oyko.auth.dto.UserSummary(u.id, u.email) FROM UserModel u")
List<UserSummary> findAllSummaries();
```

- Activer le batch JPA :

```yaml
spring.jpa.properties.hibernate.jdbc.batch_size: 50
```

### 13.8 Sécurité

- bcrypt workload 12 minimum en 2026.
- JWT signé avec secret de 256 bits minimum.
- HTTPS partout en prod (Let's Encrypt sur Railway, gratuit).
- Headers sécurité : Content-Security-Policy, X-Frame-Options (Spring Security les ajoute par défaut).
- Validation stricte des inputs (`@Valid`).
- Rate limiting sur les endpoints sensibles (Bucket4j).

---

## 14. Anti-patterns à éviter

**1. Injecter avec `@Autowired` sur champ.** Toujours injection par constructeur.

**2. Utiliser `field injection` ou `setter injection`.** Idem.

**3. Mettre `@Transactional` sur les controllers.** Toujours au niveau service.

**4. Exposer des entités JPA dans les controllers.** Toujours passer par DTO.

**5. Avoir `spring.jpa.hibernate.ddl-auto: update` en prod.** Toujours `validate`.

**6. Stocker des secrets en clair dans `application.yml`.** Variables d'environnement.

**7. Mettre la logique métier dans les controllers.** Les controllers ne font que mapper HTTP → service.

**8. Catch des `Exception` génériques.** Catch précis, gestion par type.

**9. Logger des données sensibles (mots de passe, tokens).** Filtrer dans les logs.

**10. Tester avec H2 alors que la prod est PostgreSQL.** Testcontainers obligatoire.

**11. Utiliser `java.util.Date`.** Toujours `java.time` (Instant, LocalDate, LocalDateTime).

**12. Hash les mots de passe avec MD5/SHA-1.** bcrypt, Argon2, ou PBKDF2 minimum.

**13. Lazy loading hors transaction.** Convertir en DTO avant de sortir.

**14. Oublier les index sur les colonnes recherchées.** Index sur email, foreign keys, dates.

**15. Coupler le domaine à JPA.** Séparer Entity (domaine) et Model (JPA).

---

## 15. Ressources pour aller plus loin

### 15.1 Documentation officielle

- [Spring Boot Reference 4.x](https://docs.spring.io/spring-boot/reference/)
- [Spring Framework Reference 7.x](https://docs.spring.io/spring-framework/reference/)
- [Spring Security Reference](https://docs.spring.io/spring-security/reference/)
- [JPA / Hibernate User Guide](https://docs.jboss.org/hibernate/orm/current/userguide/html_single/Hibernate_User_Guide.html)
- [Java 25 Documentation](https://docs.oracle.com/en/java/javase/25/)

### 15.2 Blogs et ressources techniques

- **Baeldung** ([baeldung.com](https://baeldung.com)) : référence absolue pour les tutos Spring.
- **Spring.io Blog** ([spring.io/blog](https://spring.io/blog)) : annonces et best practices officielles.
- **Reflectoring** ([reflectoring.io](https://reflectoring.io)) : articles approfondis Spring.
- **Vlad Mihalcea** ([vladmihalcea.com](https://vladmihalcea.com)) : LE référent JPA/Hibernate.

### 15.3 Livres

- _Spring Boot in Action_ (Craig Walls)
- _High-Performance Java Persistence_ (Vlad Mihalcea) : indispensable JPA avancé
- _Effective Java_ (Joshua Bloch) : best practices Java intemporelles

### 15.4 Veille technique 2026

- Suivre les release notes Spring Boot (4.0, 4.1, 4.2...)
- Suivre les JEPs (Java Enhancement Proposals) pour les évolutions du langage
- Conférences : Devoxx France, Spring I/O, JFokus
- Newsletter : ThisWeekInSpring (newsletter hebdomadaire officielle Spring)

### 15.5 Communauté

- Stack Overflow tags : `spring-boot`, `spring-data-jpa`, `spring-security`
- Reddit : r/java, r/SpringBoot
- Discord/Slack : SpringDevs

---

## Annexe A : Cheat sheet des annotations Spring courantes

| Annotation                          | Couche       | Rôle                          |
| ----------------------------------- | ------------ | ----------------------------- |
| `@SpringBootApplication`            | Principale   | Active Spring Boot            |
| `@Component`                        | Toutes       | Bean Spring générique         |
| `@Service`                          | Domain       | Bean de service métier        |
| `@Repository`                       | Data         | Bean de persistance           |
| `@RestController`                   | Presentation | Controller REST               |
| `@Configuration`                    | Config       | Classe de configuration       |
| `@Bean`                             | Config       | Méthode produisant un bean    |
| `@Value`                            | Toutes       | Injection de valeur de config |
| `@ConfigurationProperties`          | Config       | Mapping configuration → POJO  |
| `@Transactional`                    | Service      | Méthode transactionnelle      |
| `@PreAuthorize`                     | Toutes       | Vérification d'autorisation   |
| `@Valid`                            | Controller   | Déclenche la validation       |
| `@RequestMapping`                   | Controller   | Mapping URL                   |
| `@GetMapping`, `@PostMapping`, etc. | Controller   | Mapping URL + méthode HTTP    |
| `@RequestBody`                      | Controller   | Désérialise body JSON         |
| `@PathVariable`                     | Controller   | Variable d'URL                |
| `@RequestParam`                     | Controller   | Paramètre de query            |
| `@AuthenticationPrincipal`          | Controller   | User connecté                 |
| `@Entity`                           | Data         | Entité JPA                    |
| `@Table`                            | Data         | Nom de la table               |
| `@Id`                               | Data         | Clé primaire                  |
| `@Column`                           | Data         | Colonne SQL                   |
| `@OneToMany`, `@ManyToOne`, etc.    | Data         | Relations JPA                 |
| `@Query`                            | Data         | Requête JPQL/SQL custom       |

---

## Annexe B : Commandes essentielles

```bash
# Démarrer l'app en dev
./mvnw spring-boot:run

# Builder le projet
./mvnw clean install

# Lancer les tests
./mvnw test

# Lancer un seul test
./mvnw test -Dtest=AuthServiceUnitTest

# Builder sans tests
./mvnw clean package -DskipTests

# Activer un profil
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# Voir les dépendances
./mvnw dependency:tree

# Vérifier les vulnérabilités
./mvnw org.owasp:dependency-check-maven:check

# Builder l'image Docker
docker build -t oyko-backend:latest .

# Lancer en Docker
docker run -p 8080:8080 --env-file .env oyko-backend:latest

# Démarrer PostgreSQL en local
docker compose up -d
```

---

## Conclusion

Tu as maintenant un guide complet qui couvre l'écosystème Spring Boot 4 / Java 25 appliqué à Oyko. La progression recommandée :

**Semaine 1.** Setup environnement, génération projet, premier endpoint `/auth/register` fonctionnel.

**Semaine 2.** Persistance complète (JPA, Flyway, Testcontainers), tests unitaires et d'intégration.

**Semaine 3.** Spring Security + JWT, endpoints `/auth/login` et `/auth/refresh`.

**Semaine 4.** ArchUnit, modules `account/` et `transaction/`.

**Semaine 5+.** Intégration Bridge, observabilité, Docker.

Tu peux développer Oyko à ton rythme, et chaque section de ce guide reste une référence consultable. Les principes énoncés s'appliquent à n'importe quel projet Spring Boot que tu attaqueras en alternance.
