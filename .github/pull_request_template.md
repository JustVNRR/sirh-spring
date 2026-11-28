## Summary

<!-- Briefly describe what this PR introduces or fixes. -->

## Linked User Stories

- US-XXX:

## Changes

- **Domain / Application**:
- **Infrastructure / Persistence**:
- **REST / OpenAPI**:
- **Config / Tooling**:

## Database Migrations (Flyway) & Configuration

- [ ] New Flyway SQL migration(s) added and tested against a clean MariaDB 11 instance
- [ ] No breaking changes to existing configuration keys (or documented in `application-dev.example.yml` and `README.md`)

## Definition of Done

- [ ] ArchUnit rules green (`sirh-architecture-tests`) — zero cross-module imports
- [ ] Unit tests green
- [ ] Integration tests green with Testcontainers MariaDB (`mvn -B verify`)
- [ ] Zero compiler warnings (`-Xlint:all -Werror`), Spotless & SpotBugs passing
- [ ] RBAC & ABAC anti-IDOR rules enforced and tested
- [ ] OpenAPI documentation and `sirh-api/sirh.http` updated
