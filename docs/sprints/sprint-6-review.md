# Sprint 6 Review — `v1.0.0` (Cloud Readiness & Final Security Audit)

- **Scope**: `US-033` & `US-034` (8 story points)
- **Final Velocity**: **146 / 146 story points (100 %)** across all 7 sprints (`Sprint 0` → `Sprint 6`)
- **Final API Coverage**: **108 / 108 REST endpoints (100 %)** across all 6 isolated MariaDB schemas

## Delivered Artifacts
1. **Azure Blob Storage / Azurite (`US-033`)**:
   - `AzureBlobFileStorageService` (`com.azure:azure-storage-blob` + `com.azure:azure-identity`) conditionally activated when `sirh.storage.provider=azure-blob`.
   - Supports connection string (local Azurite / key) and passwordless `DefaultAzureCredential` (`sirh.storage.azure.account-endpoint`) for Azure Managed Identity / Entra ID.
   - Pre-upload AES-256-GCM encryption for `StorageScope.EMPLOYEE_SENSITIVE`, cleartext for `StorageScope.COMMON_PUBLIC`, strict storage key validation, and live `isHealthy()` probe.
   - Unit tests (`AzureBlobFileStorageServiceTest`) + real Azurite Testcontainers integration tests (`AzureBlobStorageAzuriteIT`).
2. **Final Automated Security Audit & OpenAPI `1.0.0` (`US-034`)**:
   - `SecurityAuditEndpointsIT`: Default-Deny `401 Unauthorized` + `application/problem+json` across all 6 business modules, RBAC & ABAC Anti-IDOR `403 Forbidden` matrix across all 6 modules, `SecurityHeadersFilter` verification on `200`/`401`/`403` responses, and OpenAPI 3.1 `bearerAuth` JWT scheme & `1.0.0` verification on `/v3/api-docs`.
   - `OpenApiConfig` updated to `1.0.0` with global `bearerAuth` `SecurityRequirement`.
   - Test suite consolidation (`AbstractIntegrationTest.loginAccessToken(...)`) and unit-test constructor alignment (`HealthServicesTest`, `InternalLifeServicesTest`).

## Verification Commands
```bash
cd sirh-spring
docker compose --profile azure up -d
mvn -B spotless:check test-compile spotbugs:check
mvn -B verify
```
