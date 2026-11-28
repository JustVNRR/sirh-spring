# Sprint 3 Review — `v0.4.0` (Santé au Travail, Scheduler & Notifications — MVP Complet)

## Périmètre livré (13 pts — 115/146 pts cumulés, 80/108 endpoints cumulés)

### US-025 (5 pts) — CRUD Visites Médicales & Secret Médical (7 endpoints)
- Schéma isolé **`sirh_health`** (`V1__init_health_schema.sql` : tables `medical_visits` & `notifications`).
- Endpoints `/api/v1/medical-visits` : liste paginée filtrable (`employeeId`, `visitType`, `fromDate`, `toDate`, `carriedOut`), détail, téléchargement déchiffré de la convocation (`/{id}/convocation-file`) et du rapport médical (`/{id}/report-file`), planification multipart (convocation obligatoire + validation Magic Bytes + chiffrement AES-256-GCM), mise à jour avec verrouillage optimiste (`rowVersion` → `409 Conflict`), et suppression (base + fichiers chiffrés).
- **ABAC Secret Médical** : accès strictement restreint au salarié concerné (`medical-visits:read:self`) et aux profils RH+ (`medical-visits:read:all`). Les managers directs reçoivent systématiquement `403 Forbidden`.

### US-026 (5 pts) — Scheduler Quotidien `04:00 Europe/Paris`
- `DailyRegulatoryReminderScheduler` (`@Scheduled(cron = "0 0 4 * * *", zone = "Europe/Paris")`) avec verrou local `AtomicBoolean` et idempotence stricte par horodatages persistés en base :
  - **Visites médicales `[J, J+5]`** (`carriedOut = false && reminderSentAtUtc == null`) : notification in-app (`MEDICAL_VISIT_REMINDER`) + email HTML/texte au salarié + mise à jour `reminder_sent_at_utc`.
  - **Expirations RQTH & Titres de séjour à J-30 et J-7** via le port inter-modules `ExpiringDocumentsPort` (implémenté par `sirh-module-human-resources`) et la recherche de destinataires RH actifs via `IdentityUserProvisioningService` : notifications + emails envoyés au salarié et aux utilisateurs HR/Admin/SuperAdmin (dédupliqués) + marquage `expiry_reminder_30_sent_at` / `expiry_reminder_7_sent_at`.

### US-027 (3 pts) — Centre de Notifications (5 endpoints)
- Endpoints `/api/v1/notifications`, `/unread-count`, `PATCH /{id}/read`, `POST /read-all`, `DELETE /{id}` avec isolation ABAC Self stricte (`403` sur toute tentative cross-utilisateur).
- `NotificationLookupUseCase` branché sur `GET /api/v1/auth/me` pour exposer le compteur réel `unreadNotificationsCount`.

## Tests & Qualité
- Tests unitaires : `HealthServicesTest` (secret médical, convocation obligatoire, ABAC notifications, non-duplication scheduler).
- Tests d'intégration Testcontainers MariaDB 11 : `HealthAndNotificationsIT` (cycle complet 12 endpoints + secret médical manager 403 + exécution idempotente du job quotidien + vérification `unreadNotificationsCount` dans `/api/v1/auth/me`).
- Isolation inter-modules ArchUnit préservée à 100 % (aucun import direct entre modules métiers).
