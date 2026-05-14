# Oyko Backend

Backend Spring Boot de gestion de finances personnelles : budget, transactions, patrimoine, charges fixes, avec integration bancaire DSP2-ready.

## Stack technique

| Composant | Version |
|-----------|---------|
| Java | 25 |
| Spring Boot | 4.0.6 |
| Spring Security | 7.0 (JWT stateless) |
| PostgreSQL | 17 |
| Hibernate | 7.2 |
| Flyway | Migrations SQL |
| Testcontainers | PostgreSQL reel en test |
| ArchUnit | 1.3 (16 regles) |
| springdoc-openapi | Swagger UI |
| Docker | Multi-stage build |

## Architecture

```
presentation/    REST controllers, DTOs (request/response records)
     |
domain/          Services (@Transactional), entities (records purs)
     |
data/            JPA models (@Entity, soft delete), repositories
     |
converter/       Model <-> Entity mapping
```

Architecture 4 couches verifiee automatiquement par 16 regles ArchUnit :
- Domain ne depend pas de JPA ni de Spring Web
- Presentation ne depend pas de Data
- Pas de cycles entre modules
- Constructor injection uniquement
- @Transactional uniquement sur les services

## Quickstart

```bash
# Demarrer PostgreSQL
docker compose up -d postgres

# Lancer l'application
JWT_SECRET="your-secret-at-least-64-chars-long-for-hmac-sha512" ./mvnw spring-boot:run

# Lancer les tests (120+)
./mvnw clean verify
```

Swagger UI : http://localhost:8080/swagger-ui/index.html

Health check : http://localhost:8080/actuator/health

## Modules

| Module | Endpoints | Description |
|--------|-----------|-------------|
| Auth | 4 | Register, login, refresh, logout (JWT + BCrypt 12) |
| Profile | 4 | User profile CRUD + data reset |
| Accounts | 4 | Comptes bancaires manuels |
| Categories | 4 | Categories systeme + utilisateur, protection systeme |
| Transactions | 6 | CRUD + import batch idempotent + bulk delete + pagination/filtres |
| Recurring | 5 | Charges fixes avec timeline, agregations, toggle |
| Budget | 1 | Agregateur mensuel (profil + enveloppes + charges + transactions) |
| Investments | 4 | Patrimoine actif avec plus-values et repartition par type |
| Liabilities | 4 | Dettes avec calcul prochain prelevement |
| Dashboard | 1 | Agregation complete de tous les modules |
| Bank | 3 | Connect, sync, webhook (multi-provider mock/Bridge) |

**Total : 40 endpoints, 125 tests, 84% line coverage**

## Securite

- JWT stateless : access token 15min, refresh token 7 jours (hashe SHA-256 en DB)
- BCrypt 12 rounds pour les mots de passe
- AES-256-GCM pour les tokens bancaires en base (EncryptedStringConverter)
- ProblemDetail RFC 7807 pour toutes les erreurs (401, 403, 404, 409)
- Soft delete systematique (donnees jamais supprimees physiquement)
- Montants stockes en centimes (pas de flottants)

## Tests

```
125 tests : 0 failures
Line coverage : 84.1%
Method coverage : 88.4%
Class coverage : 100%
ArchUnit : 16 regles, 0 violation
```

- Tests unitaires : Mockito, pas de Spring context
- Tests integration : MockMvc + Testcontainers (PostgreSQL reel)
- Tests architecture : ArchUnit (couches, nommage, conventions)

Rapport JaCoCo : `target/site/jacoco/index.html` apres `./mvnw clean verify`

## Choix techniques notables

- **Records Java** pour les entites domaine (immutables, pas de JPA) et les DTOs
- **Multi-provider bancaire** : interface `BankAggregatorClient` avec `MockBankAggregatorClient` (dev/demo) et `BridgeSandboxClient` prevu. Switch via `BANK_PROVIDER=mock|bridge`
- **Mapping FR/EN dans les controllers** : API en francais (nom, montant, depense), domaine en anglais. Le service ne connait pas la langue
- **Soft delete avec @SQLRestriction** : les requetes Hibernate excluent automatiquement les enregistrements supprimes
- **PeriodResolver** : resolution de periodes (this-week, this-month, last-month) pour les filtres de transactions
- **NextOccurrenceCalculator** : calcul de la prochaine echeance avec gestion des limites de mois (31 fevrier -> 28)
- **Ownership implicite** : `findByIdAndUserId` sur chaque entite, pas de middleware generique

## Base de donnees

9 migrations Flyway :
- Tables : users, refresh_tokens, accounts, transaction_categories, transactions, recurring_charges, patrimony_assets, patrimony_liabilities, bridge_connections, bridge_webhooks_received, audit_log
- 17 categories systeme par defaut (12 depenses + 5 revenus)
- Triggers `updated_at` automatiques
- Index partiels sur les colonnes filtrees (soft delete, status)

## Roadmap V2

- [ ] BridgeSandboxClient : integration HTTP reelle avec l'API Bridge sandbox
- [ ] Verification email (`/auth/verify`)
- [ ] Multi-devise (EUR par defaut, conversion via API externe)
- [ ] Notifications (charges fixes a venir, budget depasse)
- [ ] Export CSV/PDF des transactions
- [ ] Historique des soldes (graphiques)
