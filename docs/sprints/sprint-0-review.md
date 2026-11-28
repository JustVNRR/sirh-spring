# Sprint 0 Review — Socle Technique, Monolithe Modulaire & Auth (`v0.1.0`)

## Delivered User Stories (39 / 39 pts)
- **US-001 (3 pts)**: Maven multi-module reactor (Java 21 / Spring Boot 3.4.5), `docker-compose.yml` (MariaDB 11 + `init-schemas.sql` + Mailpit + optional Azurite), `sirh-architecture-tests` (ArchUnit), `GET /health`.
- **US-002 (5 pts)**: Shared building blocks (`BaseEntity`, `AuditableEntity`, `UuidV7Generator`, `Result`/`DomainError`, `SlugGenerator`, `SiretValidator`, `PagedRequest`/`PagedResult<T>`), JPA Auditing, RFC 9457 `ProblemDetail`, `CorrelationIdFilter`, `SecurityHeadersFilter`, Logback JSON, Springdoc OpenAPI 3.1 + Swagger UI.
- **US-003 (5 pts)**: `FileStorageService`, `LocalFileStorageService`, `AesGcmCryptoService` (dedicated `sirh.encryption.master-key`, 12-byte IV, 128-bit GCM tag), `MagicBytesFileValidator` (`.pdf`, `.png`, `.jpg`, `.jpeg`, `.webp`, <= 20 MB).
- **US-004 (5 pts)**: `POST /api/v1/auth/login` (HMAC-SHA256 JWT 15m + opaque SHA-256 Refresh Token 7d + inactive user 401).
- **US-005 (5 pts)**: `POST /api/v1/auth/refresh` (strict rotation + family reuse theft detection), `POST /api/v1/auth/logout`, `POST /api/v1/auth/logout-all`.
- **US-006 (3 pts)**: Account lockout (5 consecutive failures -> 15 min lock -> 423 Locked) + Bucket4j IP rate limiting on `/api/v1/auth/*` (429 `application/problem+json`).
- **US-007 (2 pts)**: `POST /api/v1/auth/password/change` (authenticated, complexity >= 10 chars, revokes active sessions).
- **US-008 (5 pts)**: `POST /api/v1/auth/password/forgot` (6-digit SecureRandom OTP hashed SHA-256, TTL 15m, 60s cooldown, generic 202) & `POST /api/v1/auth/password/reset` (max 5 attempts, revokes all sessions, SMTP email via Mailpit).
- **US-009 (3 pts)**: `GET /api/v1/auth/me` (profile, roles, deduplicated union of permissions, active position via port, unread notification count via port).
- **US-010 (3 pts)**: `GET /api/v1/roles`, `GET /api/v1/permissions`, `GET /api/v1/roles/{id}/permissions`, `PUT /api/v1/roles/{id}/permissions` (anti-escalation on `SUPER_ADMIN`) + seeding of 8 roles, 55 permissions, and 3 dev demo accounts.

## Verification Commands
```bash
mvn -B spotless:check
mvn -B test-compile spotbugs:check
mvn -B verify
```
