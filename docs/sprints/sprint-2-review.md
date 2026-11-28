# Sprint 2 Review — `v0.3.0` (Native PDF Contracts & Employee Dossier — MVP Core)

## Summary
- **Story Points Delivered**: 31 pts (`US-019` → `US-024`) — Cumulative: **102 / 146 pts (69.9%)**
- **Endpoints Delivered in Sprint 2**: **25** (19 Contracts + 6 Employee Documents) — Cumulative: **68 / 108**
- **MariaDB Schemas Migrated**: `sirh_hr` (`V2`), `sirh_contracts` (`V1`) — **4 / 6 schemas live**

## Modules & Endpoints Delivered

### `sirh-module-contracts` (19 endpoints)
- **Contract Models (7)**: `GET /api/v1/contract-models`, `GET /api/v1/contract-models/variables`, `GET /api/v1/contract-models/{id}`, `POST /api/v1/contract-models`, `PUT /api/v1/contract-models/{id}`, `DELETE /api/v1/contract-models/{id}`, `POST /api/v1/contract-models/{id}/preview`
- **Employment Contracts (7)**: `GET /api/v1/contracts`, `GET /api/v1/contracts/by-position/{positionId}`, `GET /api/v1/contracts/{id}/file`, `POST /api/v1/contracts/generate`, `POST /api/v1/contracts`, `PUT /api/v1/contracts/{id}`, `DELETE /api/v1/contracts/{id}`
- **Job Sheets (5)**: `GET /api/v1/job-sheets/by-position/{positionId}`, `GET /api/v1/job-sheets/{id}/file`, `POST /api/v1/job-sheets`, `PUT /api/v1/job-sheets/{id}`, `DELETE /api/v1/job-sheets/{id}`

### `sirh-module-human-resources` — Employee Dossier (6 endpoints, module now 20/20 complete)
- `GET /api/v1/employee-documents`, `GET /api/v1/employee-documents/{id}`, `GET /api/v1/employee-documents/{id}/file`, `POST /api/v1/employee-documents`, `PUT /api/v1/employee-documents/{id}`, `DELETE /api/v1/employee-documents/{id}`

## Security & Architecture Highlights
- **100% Native Java PDF Generation (ADR-04)**: Pebble strict syntax validation (blocking `include`/`extends`/`import`), CommonMark Markdown with `escapeHtml(true)` + `sanitizeUrls(true)`, OpenHTMLtoPDF with SSRF-blocking URI resolver (`(baseUri, uri) -> null`) and A4 running header/pagination.
- **AES-256-GCM Encryption & Magic Bytes**: All contracts, job sheets, and employee documents stored in `StorageScope.EMPLOYEE_SENSITIVE`; `resident_permit_details.permit_number` encrypted in MariaDB; spoofed file uploads rejected with `400`.
- **Strict ABAC Anti-IDOR**: `DISCIPLINARY`/`DEPARTURE` invisible & `403` for Self and Manager; Manager blocked from `RIB`/`RQTH`/`RESIDENT_PERMIT` and subordinate employment contracts (`403`), while authorized on subordinate job sheets (`200`).
- **Cross-Module Integrity**: `ContractsPositionReferenceChecker` prevents deleting positions with attached contracts or job sheets (`409 Conflict`) with zero cross-module imports.

## Local Verification Commands
```bash
cd sirh-spring
mvn -B spotless:check
mvn -B test-compile spotbugs:check
mvn -B verify
```

## Next Sprint
- **Sprint 3 (`v0.4.0`, 13 pts — US-025 → US-027)**: `sirh-module-health` — Occupational Health (strict medical secrecy), Daily 04:00 Europe/Paris Scheduler (medical visit reminders + RQTH/ResidentPermit J-30/J-7 alerts), and Notification Center (12 endpoints — **Full MVP**).
