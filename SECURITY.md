# Security Policy

## Supported Versions

| Version | Supported |
| ------- | --------- |
| 1.0.x   | Yes       |
| 0.x.x   | Pre-release (active development) |

## Reporting a Vulnerability

Please **do not** report security vulnerabilities through public GitHub issues.

Instead, report vulnerabilities privately via **GitHub Security Advisories** (`Security` tab -> `Report a vulnerability`).

- Initial acknowledgment: within **72 hours**
- Status update & remediation timeline: within **7 days**

## Security Baseline

`sirh-spring` enforces the following baseline controls across all modules:

- **Default-Deny Authentication**: Every endpoint requires a valid HMAC-SHA256 JWT unless explicitly marked `permitAll()`.
- **RBAC + ABAC Anti-IDOR**: 8 hierarchical system roles, 55 domain permissions, and resource-level authorization rules enforced server-side.
- **Session Hardening**: Short-lived access tokens (15 min), SHA-256 hashed opaque refresh tokens with strict rotation and family reuse theft detection, account lockout (5 attempts / 15 min), and Bucket4j IP rate limiting on `/api/v1/auth/*`.
- **Encryption at Rest**: AES-256-GCM application-level encryption with a dedicated master key (`sirh.encryption.master-key`) distinct from the JWT signing key (`sirh.jwt.signing-key`) for sensitive employee files and PII database fields.
- **Upload Validation**: Extension allowlisting, configurable size limit (20 MB), and strict magic-bytes signature inspection (`%PDF-`, PNG, JPEG, WebP).
- **Defensive HTTP Pipeline**: RFC 9457 `ProblemDetail` responses, `CorrelationIdFilter`, `SecurityHeadersFilter`, strict CORS allowlist, and zero warnings compilation (`-Werror`).
- **Automated Verification**: ArchUnit module boundary rules, CodeQL static analysis, SpotBugs, OWASP Dependency-Check (CVSS >= 4.0 fails CI), and automated security audit integration tests.
