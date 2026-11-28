# Changelog

All notable changes to `sirh-spring` are documented in this file.
This project follows [Semantic Versioning](https://semver.org/) and [Conventional Commits](https://www.conventionalcommits.org/).

## [1.0.0] - Sprint 6 (Cloud Readiness Azure Blob / Azurite & Final Security Audit)

### Added
- **Azure Blob Storage / Azurite Provider (`US-033`)**:
  - `AzureBlobFileStorageService` (`com.azure:azure-storage-blob` + `com.azure:azure-identity`) wired via `@ConditionalOnProperty(prefix = "sirh.storage", name = "provider", havingValue = "azure-blob")`.
  - Supports both connection-string (Azurite / key) and passwordless `DefaultAzureCredential` (`sirh.storage.azure.account-endpoint`) for Azure Managed Identity / Entra ID.
  - Enforces **AES-256-GCM encryption BEFORE blob upload** on `StorageScope.EMPLOYEE_SENSITIVE` (`.enc` suffix, `application/octet-stream` blob header) and cleartext storage on `StorageScope.COMMON_PUBLIC`, with path traversal key validation and live `isHealthy()` check.
  - Added unit tests (`AzureBlobFileStorageServiceTest`) and real Azurite Testcontainers integration tests (`AzureBlobStorageAzuriteIT`).
- **Automated Final Security Audit & OpenAPI 3.1 `1.0.0` (`US-034`)**:
  - `SecurityAuditEndpointsIT`: exhaustive verification of Default-Deny `401 Unauthorized` + RFC 9457 `ProblemDetail` across all 6 business modules, RBAC & ABAC Anti-IDOR `403 Forbidden` matrix across all 6 modules, `SecurityHeadersFilter` headers on `200`/`401`/`403` responses, and `/v3/api-docs` OpenAPI 3.1 `bearerAuth` JWT scheme & `1.0.0` version.
  - Upgraded `OpenApiConfig` to version `1.0.0` with global `bearerAuth` `SecurityRequirement` and consolidated `AbstractIntegrationTest.loginAccessToken(...)`.

## [0.6.0] - Sprint 5 (Structured Onboarding Quizzes — 108/108 API Endpoints Complete)

### Added
- **Onboarding Quizzes (`sirh_internal_life`, 9 endpoints — `US-031` & `US-032`)**: Flyway `V2__add_onboarding_quizzes.sql` (`onboarding_quizzes`, `onboarding_quiz_questions`, `onboarding_quiz_choices`, `onboarding_quiz_attempts`, `onboarding_quiz_attempt_answers` with cascading deletes).
- **Quiz Administration (`quizzes:write`, 6 endpoints)**: `/api/v1/onboarding-quizzes` CRUD + publish toggle (`PATCH /{id}/publish`) with strict domain publishability checks (`>= 1` question, `>= 2` choices per question, `>= 1` correct choice, and **exact 1 correct choice** for `SINGLE_CHOICE` -> `400` otherwise) plus optimistic locking (`rowVersion` -> `409`).
- **Quiz Execution, Anti-Leakage & Server-Side Grading (`quizzes:take` / `quizzes:results:all`, 3 endpoints)**:
  - Structural DTO separation (`AttemptChoiceDto` omits `isCorrect`; `QuizChoiceResponse` omits `isCorrect` and `explanation` for users without `quizzes:write`) guaranteeing zero answer leakage prior to submission.
  - `POST /api/v1/onboarding-quizzes/{id}/attempts`, `POST /api/v1/onboarding-quizzes/attempts/{attemptId}/submit` (ABAC `AttemptOwner` `403`, single submission `409`, `SINGLE_CHOICE` cardinality validation `400`, exact server-side set comparison scoring & full correction payload returned on submit), and `GET /api/v1/onboarding-quizzes/{id}/attempts` (`quizzes:results:all` vs Self).
- **Tests & Tooling**: Unit tests (`OnboardingQuizServiceTest`), Testcontainers MariaDB integration tests (`OnboardingQuizzesIT`), and Sprint 5 requests (#41–#45) in `sirh-api/sirh.http`.

## [0.5.0] - Sprint 4 (Internal Life: Common Docs, Welcome Kits, CSE & RSE)

### Added
- **Internal Life Module (`sirh_internal_life`, 19 endpoints — 6th & final MariaDB schema active)**: Flyway `V1__init_internal_life_schema.sql` (`common_documents`, `staff_representatives`, `rse_ideas`).
- **Common Documents & Welcome Kits (7 endpoints, `US-028`)**: `/api/v1/common-documents` CRUD, archive toggle, and download (`StorageScope.COMMON_PUBLIC` + Magic Bytes validation). Welcome kit filtering by `contractTypeId` automatically returns both global (`null`) and contract-specific documents. Strict CSE category enforcement (`common-docs:write:cse` restricted solely to `CSE_PV`, `CSE_BDE`, `HARASSMENT_BEST_PRACTICES` — `403` on all other categories).
- **Staff Representatives Directory (5 endpoints, `US-029`)**: `/api/v1/staff-representatives` CRUD with company/employee validation, mandate date coherence, unique `(companyId, email)` (`409 Conflict`), and `staff-reps:write` reserved to HR/Admin/CSE.
- **RSE Idea Box (7 endpoints, `US-030`)**: `/api/v1/rse-ideas` CRUD + HR review workflow (`PATCH /{id}/status` reserved to `rse:treat`). Optional attachments encrypted AES-256-GCM (`StorageScope.EMPLOYEE_SENSITIVE`). Author editing (`PUT`) and deletion (`DELETE`) strictly locked once status leaves `SUBMITTED` (`409` / `403`).
- **Cross-Module Integrity & Tests**: `InternalLifeReferenceChecker` protecting `ContractType` and `Location` deletions (`409`), unit tests (`InternalLifeServicesTest`), Testcontainers MariaDB integration tests (`InternalLifeIT`), and Sprint 4 requests in `sirh-api/sirh.http`.

## [0.4.0] - Sprint 3 (Occupational Health, Daily Scheduler & Notifications — Full MVP)

### Added
- **Health Module (`sirh_health`, 12 endpoints)**: Flyway `V1__init_health_schema.sql` (`medical_visits` & `notifications`), `MedicalVisit` CRUD (7 endpoints) with mandatory encrypted convocation upload, optional encrypted medical report, Magic Bytes validation, optimistic locking (`rowVersion` 409), and strict **Medical Secrecy ABAC** (Employee Self & HR+ only; direct Manager strictly denied `403`).
- **Daily Regulatory Scheduler (`04:00 Europe/Paris`)**: `DailyRegulatoryReminderService` + `DailyRegulatoryReminderScheduler` (`@Scheduled(cron = "0 0 4 * * *", zone = "Europe/Paris")`, single-flight lock + DB timestamp idempotency) automating reminders for upcoming medical visits in `[J, J+5]` (`carriedOut = false && reminderSentAtUtc == null`) and RQTH / Resident Permit expiration alerts at **J-30** and **J-7** (notifying both employee and active HR/Admin/SuperAdmin users via in-app notification + HTML/text email without duplicates).
- **Notifications Center (5 endpoints) & Cross-Module Ports**: `NotificationEndpoint` (`/api/v1/notifications`, `/unread-count`, `PATCH /{id}/read`, `POST /read-all`, `DELETE /{id}`) with strict ABAC Self isolation (`403` cross-user), `NotificationLookupUseCase` wired into `GET /api/v1/auth/me` for live `unreadNotificationsCount`, plus `ExpiringDocumentsPort` (implemented in `sirh-module-human-resources`) and `findActiveRecipientsByRoleCodes` (implemented in `sirh-module-identity`) preserving 100% ArchUnit module isolation.
- **Tests & Tooling**: Unit tests (`HealthServicesTest`), Testcontainers MariaDB integration tests (`HealthAndNotificationsIT`), and Sprint 3 requests in `sirh-api/sirh.http`.

## [0.3.0] - Sprint 2 (Native PDF Contracts & Employee Dossier — MVP Core)

### Added
- **Contracts Module (`sirh_contracts`, 19 endpoints)**: Flyway `V1__init_contracts_schema.sql`, `ContractModel` CRUD with strict Pebble template syntax validation & forbidden-directive protection (`include`/`extends`/`import`), standardized variables catalog (`GET /api/v1/contract-models/variables`), live native Java PDF preview (`POST /api/v1/contract-models/{id}/preview`), 100% Java native PDF renderer (`PebbleCommonMarkPdfContractGenerator`: Pebble + CommonMark `escapeHtml(true)` + OpenHTMLtoPDF with SSRF-blocking URI resolver & A4 pagination), `EmploymentContract` generation/import/status tracking/download/delete (AES-256-GCM encrypted in `StorageScope.EMPLOYEE_SENSITIVE`, 1 contract max per position -> 409, ABAC Self/HR+ only — Manager 403), `JobSheet` unique-per-position PDF CRUD (ABAC Self/Manager/HR+), and `ContractsPositionReferenceChecker` blocking deletion of positions linked to a contract or job sheet (409).
- **Employee Dossier (`sirh-module-human-resources`, 6 endpoints)**: Flyway `V2__add_employee_documents.sql`, 6 document categories (`PERSONAL_FILE`, `PERSONAL_EVENTS`, `CONTRACTUAL_ELEMENTS`, `DISCIPLINARY`, `DEPARTURE`, `INTEGRATION`), encrypted multipart uploads with Magic Bytes validation, strict ABAC masking (`DISCIPLINARY`/`DEPARTURE` hidden & 403 without `employee-docs:read:sensitive`; Manager blocked from `RIB`, `RQTH_CERTIFICATE`, `RESIDENT_PERMIT`), and atomic specializations `RqthCertificateDetails` & `ResidentPermitDetails` (with `permit_number` encrypted AES-256-GCM in MariaDB and J-30/J-7 reminder columns ready for Sprint 3 scheduler).
- **Tests & Tooling**: Unit tests (`EmployeeDocumentServiceTest`, `ContractsServicesTest`), Testcontainers MariaDB integration tests (`EmployeeDocumentsIT`, `ContractsAndJobSheetsIT`), and Sprint 2 requests in `sirh-api/sirh.http`.

## [0.2.0] - Sprint 1 (Organization & Human Resources Core)

### Added
- **Organization Module (`sirh_organization`)**: Flyway `V1__init_organization_schema.sql`, Clean Architecture CRUD for Companies (SIRET Luhn validation, auto-unique slug, default `Syntec`, optimistic `rowVersion`, status toggle), Locations (company linkage, publish toggle, delete reference check 409), ContractTypes (4 system types seeded `CDI`/`CDD`/`APPRENTISSAGE`/`CONTRAT_PRO` protected with 403, custom CRUD + delete reference check 409), and fixed 8-entry Departments catalog (`GET /api/v1/departments`).
- **Human Resources Module (`sirh_hr`)**: Flyway `V1__init_hr_schema.sql`, Clean Architecture CRUD for Employees (auto-generated unique professional email `<initial><last>@<companySlug>.fr`, Identity user account provisioning & anti-escalation 403, deactivate/activate with session revocation, AES-256-GCM encryption on `nationalId`), EmergencyContacts (max 2 per employee -> 422, AES-256-GCM encryption on all nominative/contact fields, Self/HR ABAC), and Positions (active-position rules, date & self-manager validation, location-company coherence, delete reference check 409).
- **ABAC & Inter-Module Lookup**: `HumanResourcesLookupUseCase` wired into `/api/v1/auth/me` (returns active position), `LocationReferenceChecker` & `ContractTypeReferenceChecker` enforced on deletes, strict Manager projection stripping sensitive PII (`nationalId`, `personalEmail`, `personalPhone`, `address`).
- **Dev Demo Data Seeding (`@Order(20)` & `@Order(30)`)**: Nova Conseil, Siège Paris, and 3 demo employees in hierarchy (Marie Laurent -> Julien Moreau -> Camille Dubois) with active CDI positions.
- **Tests & Tooling**: Unit tests (`OrganizationServicesTest`, `HumanResourcesServicesTest`), Testcontainers MariaDB integration tests (`OrganizationIT`, `HumanResourcesIT`), and Sprint 1 requests added to `sirh-api/sirh.http`.

## [0.1.0] - Sprint 0 (Foundation, Modular Monolith & Identity/Auth)

### Added
- Maven multi-module project structure (Java 21 LTS, Spring Boot 3.4.5, MariaDB 11, Mailpit, optional Azurite).
- Isolated 6-schema MariaDB initialization (`sirh_identity`, `sirh_organization`, `sirh_hr`, `sirh_contracts`, `sirh_health`, `sirh_internal_life`).
- Shared building blocks: `BaseEntity`, `AuditableEntity`, `UuidV7Generator`, `Result`/`DomainError`, `SlugGenerator`, `SiretValidator`, `PagedRequest`/`PagedResult<T>`, inter-module port contracts, `AesGcmCryptoService`, `LocalFileStorageService`, `MagicBytesFileValidator`, `SmtpEmailService`.
- Defensive HTTP pipeline: `CorrelationIdFilter`, `SecurityHeadersFilter`, Bucket4j `AuthRateLimitFilter`, RFC 9457 `GlobalExceptionHandler`, structured JSON logging (Logback + Logstash encoder), Springdoc OpenAPI 3.1 + Swagger UI.
- `GET /health` endpoint checking API, MariaDB connectivity, and storage provider health.
- Identity module (`sirh_identity` Flyway V1 migration): JWT HMAC-SHA256 (15m), opaque SHA-256 refresh tokens (7d) with rotation & family reuse theft detection, logout & logout-all, account lockout (5 failures / 15m), password change, OTP 6-digit password reset flow (15m TTL, 60s cooldown, max 5 attempts), `/api/v1/auth/me`, RBAC role & permission management (8 roles, 55 permissions, anti-escalation protection on `SUPER_ADMIN`).
- Development demo seed (`admin.rh@nova-conseil.fr`, `manager.rh@nova-conseil.fr`, `employe.rh@nova-conseil.fr`).
- ArchUnit architectural governance suite (`sirh-architecture-tests`) and Testcontainers MariaDB integration tests (`sirh-integration-tests`).
- GitHub Actions CI (`ci.yml`), CodeQL (`codeql.yml`), Dependabot (`dependabot.yml`), and PR template.
