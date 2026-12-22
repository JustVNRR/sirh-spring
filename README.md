# SIRH — Java 21 / Spring Boot Modular Monolith HR API

[![CI](https://img.shields.io/badge/CI-GitHub%20Actions-2088FF?logo=githubactions&logoColor=white)](.github/workflows/ci.yml)
[![CodeQL](https://img.shields.io/badge/CodeQL-Security%20Analysis-24292F?logo=github&logoColor=white)](.github/workflows/codeql.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
[![Java 21](https://img.shields.io/badge/Java-21%20LTS-ED8B00?logo=openjdk&logoColor=white)](https://adoptium.net/)
[![Spring Boot 4](https://img.shields.io/badge/Spring%20Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![MariaDB 11](https://img.shields.io/badge/MariaDB-11-003545?logo=mariadb&logoColor=white)](https://mariadb.org/)

A frontend-agnostic, production-grade Human Resources Information System (SIRH) REST API engineered as a Clean Architecture Modular Monolith in **Java 21 LTS**, **Spring Boot 4.2**, and **MariaDB 11**, enforcing strict module boundaries with ArchUnit, RFC 9457 error handling, hybrid RBAC/ABAC anti-IDOR authorization, and AES-256-GCM encryption at rest.

---

## Architecture Overview

`sirh-spring` is organized as a Maven multi-module **Modular Monolith** deployed as a single Spring Boot executable (`sirh-api`). Each business module follows **Clean Architecture** (`domain` → `application` → `infrastructure` → `presentation`) and owns an isolated MariaDB schema. Direct cross-module class imports are forbidden and automatically verified by **ArchUnit** (`tests/sirh-architecture-tests`): all inter-module collaboration goes strictly through port interfaces in `sirh-building-blocks-application` or in-process Spring domain events.

| Module | MariaDB Schema | Responsibilities |
| :--- | :--- | :--- |
| `sirh-module-identity` | `sirh_identity` | JWT auth, opaque SHA-256 refresh tokens with rotation/theft detection, account lockout, OTP password reset, 8 roles & 57 permissions |
| `sirh-module-organization` | `sirh_organization` | Companies (SIRET Luhn validation), Locations, Contract Types (system & custom), Department referentials |
| `sirh-module-human-resources` | `sirh_hr` | Employees, encrypted PII & emergency contacts, Positions & reporting lines, Employee administrative dossier (RQTH / Resident Permits) |
| `sirh-module-contracts` | `sirh_contracts` | Contract templates, 100% native Java PDF generation, employment contracts lifecycle, Job Sheets |
| `sirh-module-health` | `sirh_health` | Occupational medical visits (medical confidentiality), daily regulatory reminder jobs |
| `sirh-module-notifications` | `sirh_notifications` | Dedicated notification center, DB-backed configurable `notification_policies` & dynamic `reminder_dispatches`, persist-first SMTP retry, `NotificationPublisher` contract |
| `sirh-module-internal-life` | `sirh_internal_life` | Common documents & welcome kits, CSE staff representatives directory, RSE idea box, structured onboarding quizzes |

### Key Security & Reliability Features

- **Default-Deny + RBAC/ABAC**: Every non-public endpoint requires a valid HMAC-SHA256 JWT (15 min TTL). Resource-level ABAC rules enforce strict Self / Direct Manager / HR+ isolation and anti-privilege escalation across all 7 modules.
- **Defensive HTTP Pipeline**: `CorrelationIdFilter` (`X-Correlation-Id` in headers & MDC JSON logs), `SecurityHeadersFilter` (`nosniff`, `DENY`, `no-referrer`, strict `Permissions-Policy` & `CSP`), Bucket4j IP rate limiting on `/api/v1/auth/*` (HTTP 429), and native Spring RFC 9457 `ProblemDetail` error handling.
- **AES-256-GCM at Rest**: Sensitive employee documents (`StorageScope.EMPLOYEE_SENSITIVE`) and PII columns (`nationalId`, `EmergencyContact`) are encrypted with a dedicated master key (`sirh.encryption.master-key`) distinct from the JWT signing key (`sirh.jwt.signing-key`).
- **Magic-Bytes Upload Validation**: Every multipart file upload is validated against size limits (20 MB max), allowed extensions, and real binary signatures (`%PDF-`, PNG, JPEG, WebP).

---

## Prerequisites

- **JDK 21** (Eclipse Temurin recommended)
- **Maven 3.9+** (or `./mvnw`)
- **Docker Desktop** (for MariaDB 11, Mailpit, optional Azurite, and Testcontainers)

---

## Quick Start (After Cloning)

1. **Clone & prepare local dev configuration** (`application-dev.yml` is gitignored):

```bash
cp sirh-api/src/main/resources/application-dev.example.yml sirh-api/src/main/resources/application-dev.yml
```

2. **Start local infrastructure (MariaDB 11 + Mailpit)**:

```bash
docker compose up -d
```

3. **Run the API in `dev` profile**:

```bash
./mvnw spring-boot:run -pl sirh-api -Dspring-boot.run.profiles=dev
```

Useful local URLs:
- **Swagger UI (OpenAPI 3.1)**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON Spec**: `http://localhost:8080/v3/api-docs`
- **Healthcheck**: `http://localhost:8080/health`
- **Mailpit Web UI (SMTP inbox)**: `http://localhost:8025`

### Seeded Demo Accounts (`dev`)

Seeded automatically when `sirh.identity.seed-demo-data=true` (enabled in `dev` profile only). Password for all demo accounts: **`SirhDemo123!`**

| Email | Roles | Persona |
| :--- | :--- | :--- |
| `admin.rh@nova-conseil.fr` | `HR`, `ADMIN` | Marie Laurent — HR Director |
| `manager.rh@nova-conseil.fr` | `MANAGER` | Julien Moreau — Engineering Manager |
| `employe.rh@nova-conseil.fr` | `EMPLOYEE` | Camille Dubois — Java Software Engineer |

---

## Testing the API (Swagger/Scalar UI, Postman/Bruno/Insomnia, `.http`)

### Option 1 — Built-in OpenAPI UI

Open `http://localhost:8080/swagger-ui.html`, call `POST /api/v1/auth/login`, copy `accessToken`, click **Authorize**, and enter the JWT (Bearer persistence is enabled).

### Option 2 — Postman / Bruno / Insomnia

Import `http://localhost:8080/v3/api-docs` directly. Add the following Post-response script on `POST /api/v1/auth/login`:

```javascript
pm.collectionVariables.set("accessToken", pm.response.json().accessToken);
```

### Option 3 — Native HTTP Client (`sirh-api/sirh.http`)

Open `sirh-api/sirh.http` in IntelliJ IDEA or VS Code (REST Client extension) to execute chained login, refresh, password reset, and RBAC requests with zero copy-paste.

### JWT Workflow

```http
POST http://localhost:8080/api/v1/auth/login
Content-Type: application/json

{
  "email": "admin.rh@nova-conseil.fr",
  "password": "SirhDemo123!"
}
```

Use the returned `accessToken` in `Authorization: Bearer <accessToken>` and rotate sessions via `POST /api/v1/auth/refresh` with `refreshToken`.

---

## Storage Providers (`local` vs `azure-blob` / Azurite)

`FileStorageService` transparently encrypts `StorageScope.EMPLOYEE_SENSITIVE` files with AES-256-GCM **before** writing bytes to the configured provider (`local` filesystem or Azure Blob containers `employees-documents` and `common-documents`).

**Local filesystem (default):**

```yaml
sirh:
  storage:
    provider: local
    local-root-path: ./storage
```

**Azure Blob / Azurite:**

```bash
docker compose --profile azure up -d azurite
```

```yaml
sirh:
  storage:
    provider: azure-blob
    azure:
      connection-string: "UseDevelopmentStorage=true"
      # In production, omit connection-string and configure account-endpoint to use DefaultAzureCredential
      account-endpoint: "https://<account>.blob.core.windows.net"
      create-containers-if-missing: true
```

---

## Testing & Code Quality

```bash
# Formatting verification (Spotless / Palantir Java Format)
./mvnw -B spotless:check

# Strict compilation (-Xlint:all -Werror) + SpotBugs static analysis
./mvnw -B test-compile spotbugs:check

# Full verification: ArchUnit + Unit tests + Integration tests (Testcontainers MariaDB 11)
./mvnw -B verify
```

Three automated test suites protect the repository:
1. **`tests/sirh-architecture-tests`**: ArchUnit rules enforcing zero cross-module imports and strict Clean Architecture layers.
2. **Module Unit Tests**: Fast Mockito + AssertJ unit tests inside each module and building block.
3. **`tests/sirh-integration-tests`**: Full HTTP end-to-end tests using `@SpringBootTest`, `MockMvc`, and Testcontainers `MariaDBContainer("mariadb:11")`.

CI continuously runs Spotless, `-Werror`, SpotBugs, full `mvn verify`, blocking Trivy CVE audit (fails on `MEDIUM`/`HIGH`/`CRITICAL`), GitHub CodeQL (`java-kotlin`), and weekly Dependabot updates.

---

## Project Structure

```text
sirh-spring/
├── pom.xml                                        # Parent POM (Java 21, Spring Boot 4.2.0 BOM, quality plugins)
├── docker-compose.yml                             # MariaDB 11 + Mailpit (+ optional "azure" profile with Azurite)
├── docker/mariadb/init-schemas.sql                # 7 isolated MariaDB schemas + app privileges
├── building-blocks/
│   ├── sirh-building-blocks-domain/               # BaseEntity, AuditableEntity, UuidV7, Result/DomainError, Slug, SIRET
│   ├── sirh-building-blocks-application/          # CurrentUser, PagedResult, FileStorageService, inter-module ports
│   └── sirh-building-blocks-infrastructure/       # AesGcmCryptoService, Local & AzureBlob FileStorage, MagicBytes, SMTP, MariaDB lock
├── modules/
│   ├── sirh-module-identity/                      # Schema: sirh_identity
│   ├── sirh-module-organization/                  # Schema: sirh_organization
│   ├── sirh-module-human-resources/               # Schema: sirh_hr
│   ├── sirh-module-contracts/                     # Schema: sirh_contracts
│   ├── sirh-module-health/                        # Schema: sirh_health
│   ├── sirh-module-notifications/                 # Schema: sirh_notifications
│   └── sirh-module-internal-life/                 # Schema: sirh_internal_life
├── sirh-api/                                      # Spring Boot composition root, Security, Filters, OpenAPI, sirh.http
└── tests/
    ├── sirh-architecture-tests/                   # ArchUnit modular & layer boundary rules
    └── sirh-integration-tests/                    # MockMvc + Testcontainers MariaDB E2E & security audit tests
```

---

## Production Configuration Notes

Never commit secrets to Git. Provide these mandatory environment variables in production:

- `SPRING_DATASOURCE_URL` — MariaDB JDBC URL (e.g. `jdbc:mariadb://db.internal:3306/sirh_identity?useUnicode=true&characterEncoding=utf8`)
- `SPRING_DATASOURCE_USERNAME` / `SPRING_DATASOURCE_PASSWORD`
- `SIRH_JWT_SIGNING_KEY` — Minimum 32-character high-entropy secret for HMAC-SHA256 JWT signing
- `SIRH_ENCRYPTION_MASTER_KEY` — Minimum 32-character high-entropy secret **strictly distinct** from `SIRH_JWT_SIGNING_KEY`
- `SIRH_CORS_ALLOWED_ORIGINS` — Comma-separated explicit frontend origin allowlist (never `*`)

Mandatory production safeguards:
- Keep `sirh.identity.seed-demo-data=false` (and all `sirh.*.seed-demo-data=false`).
- Keep `spring.jpa.hibernate.ddl-auto=validate` and let Flyway execute versioned SQL migrations cleanly per module.
- Disable Swagger UI in production (`springdoc.swagger-ui.enabled=false`).

---

## Changelog & License

- Release history: [CHANGELOG.md](CHANGELOG.md)
- License: [MIT](LICENSE)
