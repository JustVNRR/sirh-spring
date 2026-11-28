# Sprint 1 Review — `v0.2.0` (Organization & Human Resources)

## Summary
- **Story Points Delivered**: 32 pts (`US-011` → `US-018`) — Cumulative: **71 / 146 pts (48.6%)**
- **Endpoints Delivered in Sprint 1**: **30** (16 Organization + 14 Human Resources) — Cumulative: **43 / 108**
- **MariaDB Schemas Migrated**: `sirh_organization` (`V1`), `sirh_hr` (`V1`)

## Modules & Endpoints Delivered

### `sirh-module-organization` (16 endpoints)
- `GET /api/v1/departments`
- `GET /api/v1/companies`, `GET /api/v1/companies/{id}`, `POST /api/v1/companies`, `PUT /api/v1/companies/{id}`, `PATCH /api/v1/companies/{id}/status`
- `GET /api/v1/locations`, `GET /api/v1/locations/{id}`, `POST /api/v1/locations`, `PUT /api/v1/locations/{id}`, `PATCH /api/v1/locations/{id}/publish`, `DELETE /api/v1/locations/{id}`
- `GET /api/v1/contract-types`, `POST /api/v1/contract-types`, `PUT /api/v1/contract-types/{id}`, `DELETE /api/v1/contract-types/{id}`

### `sirh-module-human-resources` (14 endpoints in Sprint 1)
- `GET /api/v1/employees`, `GET /api/v1/employees/{id}`, `POST /api/v1/employees`, `PUT /api/v1/employees/{id}`, `POST /api/v1/employees/{id}/deactivate`, `POST /api/v1/employees/{id}/activate`
- `GET /api/v1/employees/{employeeId}/emergency-contacts`, `POST /api/v1/employees/{employeeId}/emergency-contacts`, `PUT /api/v1/emergency-contacts/{id}`, `DELETE /api/v1/emergency-contacts/{id}`
- `GET /api/v1/employees/{employeeId}/positions`, `POST /api/v1/positions`, `PUT /api/v1/positions/{id}`, `DELETE /api/v1/positions/{id}`

## Security & Architecture Highlights
- Strict ABAC on employee profiles: Self & HR+ receive full PII; Direct Managers receive a stripped projection (`nationalId`, `personalEmail`, `personalPhone`, `address` nulled); non-related users receive `403 Forbidden`.
- AES-256-GCM transparent JPA encryption on `employees.national_id` and all nominative/contact columns of `emergency_contacts`, verified via raw JDBC assertions in `HumanResourcesIT`.
- Anti-escalation enforcement on employee creation, role updates, and activation/deactivation (`403` when HR targets `ADMIN` or `SUPER_ADMIN`).
- Inter-module referential integrity without cross-module coupling via `LocationReferenceChecker` and `ContractTypeReferenceChecker` (`409 Conflict` when deleting referenced records).

## Local Verification Commands
```bash
cd sirh-spring
mvn -B spotless:check
mvn -B test-compile spotbugs:check
mvn -B verify
```

## Next Sprint
- **Sprint 2 (`v0.3.0`, 31 pts — US-019 → US-024)**: Native PDF Contracts (`sirh-module-contracts` — 19 endpoints) & Employee Dossier (`EmployeeDocuments`, 6 endpoints) — MVP Core.
