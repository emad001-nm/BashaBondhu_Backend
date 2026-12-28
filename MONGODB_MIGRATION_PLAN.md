# BashaBondhu MySQL -> MongoDB Step-by-Step Migration Plan

Incremental dual-stack migration keeping all API contracts and business logic identical.
Total scope inventoried: **58 entities**, **57 repositories**, **16 specifications**, **7 native SQL queries**, **4 pessimistic locks**.

## Migration Checklist

### Phase 1 — Foundation (DONE)
- [x] Add `spring-boot-starter-data-mongodb` alongside JPA in `pom.xml`
- [x] Configure `spring.data.mongodb` (`uuid-representation: standard`, `auto-index-creation: true`) in `application*.yml`
- [x] Add `MongoConfig.java` with exact `BigDecimal <-> Decimal128` converters
- [x] Add `JpaDualStackConfig.java` to separate JPA and MongoDB repository scanning cleanly
- [x] Add `mongodb` service to `compose.yaml` and `MONGODB_URI` to `.env*.example`
- [x] Convert first module: `settings` (`PlatformSettings`, `PlatformSettingsRepository`)

### Phase 2 — Simple Modules (DONE)
- [x] `location` (1 entity, 1 repo)
- [x] `promotion` (1 entity, 1 repo, 1 spec -> `MongoTemplate` Criteria)
- [x] `commission` (2 entities, 2 repos + custom `$group` sum aggregations)
- [x] `servicearea` (2 entities, 2 repos)
- [x] `warranty` (2 entities, 2 repos, 2 specs -> `MongoTemplate` Criteria)
- [x] `payout` (2 entities, 2 repos, 1 spec -> `MongoTemplate` Criteria + custom sum aggregation)

### Phase 3 — Auth, Access & Admin (DONE)
- [x] `auth` (1 entity, 1 repo, 1 spec -> `MongoTemplate` Criteria, 1 native query -> MongoDB `$group` aggregation, sparse unique phone index)
- [x] `access` (2 entities, 2 repos — `UserAccessRole` stores `userId`/`roleId` directly without JPA joins)
- [x] `admin` (2 entities, 2 repos, 1 spec -> `MongoTemplate` Criteria; `AdminAuditRepository` remains append-only)
- [x] Replaced all `UserAccount` `Specification` callers across `servicearea`, `payout`, `booking`, `provider`, `refund`, `review` with `users.search(...)` / `users.findMatchingIds(...)`

### Phase 4 — Catalog & Provider (DONE)
- [x] `catalog` (3 entities, 3 repos, 1 spec -> `MongoTemplate` Criteria, embedded tasks/charges/adjustments arrays, MongoDB `$group` aggregation for `categoryPopularity`)
- [x] `provider` (3 entities, 3 repos — embedded `languages`, `skills`, `workingSchedule`, `blockedDates`, `portfolioImages` inside `provider_public_profiles`)

### Phase 5 — Transactional & Financial Modules (DONE)
- [x] `booking` (7 entities, 7 repos, 1 spec -> `MongoTemplate` Criteria, `@Version` optimistic concurrency, `$group` aggregations)
- [x] `quotation` (3 entities, 3 repos, 1 spec -> `MongoTemplate` Criteria, native suspicious-price check -> batch Mongo lookup)
- [x] `payment` (4 entities, 4 repos, 1 spec -> `MongoTemplate` Criteria, native `NOT EXISTS` checks -> `findDistinct` + `$nin`)
- [x] `refund` (4 entities, 4 repos, 1 spec -> `MongoTemplate` Criteria)

### Phase 6 — Experience & Support Modules (DONE)
- [x] `review` (5 entities, 5 repos, 1 spec -> `MongoTemplate` Criteria, `$group` aggregations for ratings & burst fraud detection)
- [x] `dispute` (4 entities, 4 repos, 1 spec -> `MongoTemplate` Criteria)
- [x] `notification` (4 entities, 4 repos, 2 specs -> `MongoTemplate` Criteria, embedded announcement `channels`)
- [x] `support` (5 entities, 5 repos, 1 spec -> `MongoTemplate` Criteria, batched priority lookup in `summary()`)

### Phase 7 — Cutover & Cleanup (DONE)
- [x] Verified zero remaining JPA / Hibernate / MySQL / SQL imports across all Java files
- [x] Enabled conditional `MongoTransactionManager` (`MONGODB_TRANSACTIONS_ENABLED=true` default in prod for Atlas / Replica Set)
- [x] Removed `spring-boot-starter-data-jpa`, `mysql-connector-j`, and `JpaDualStackConfig.java`
- [x] Removed `spring.datasource.*` / `spring.jpa.*` / `hikari` from `application*.yml`
- [x] Removed `mysql` service from `compose.yaml` and updated `.env*.example` to `MONGODB_URI`
- [x] Archived legacy SQL files under `ops/legacy-mysql/`
- [ ] Run full backend build & regression test suite locally (`./build-backend.sh -DskipTests package`)
- [ ] Migrate existing production MySQL data (if any) into MongoDB collections (`UUID`, `Decimal128`, `Instant`)

## Important Notes
1. **Boxed `@Version private Long version`** is required in Spring Data MongoDB so new documents (`version == null`) insert cleanly instead of throwing optimistic locking errors.
2. **Money fields** use `Decimal128` automatically via `MongoConfig` converters.
3. **Production MongoDB**: Use MongoDB Atlas (or a Replica Set) in the **same region** as the backend (e.g. Singapore) so transactions & low latency work properly.
