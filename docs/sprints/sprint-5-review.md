# Sprint 5 Review — `v0.6.0` (Structured Onboarding Quizzes)

- **Scope**: `US-031` & `US-032` (10 story points, 9 REST endpoints)
- **Cumulative API Coverage**: **108 / 108 endpoints (100 %)** across all 6 business modules (`sirh_identity`, `sirh_organization`, `sirh_hr`, `sirh_contracts`, `sirh_health`, `sirh_internal_life`)
- **Cumulative Velocity**: **138 / 146 story points**

## Delivered Artifacts
1. **Database (`sirh_internal_life` Flyway V2)**:
   - `V2__add_onboarding_quizzes.sql`: `onboarding_quizzes`, `onboarding_quiz_questions`, `onboarding_quiz_choices`, `onboarding_quiz_attempts`, `onboarding_quiz_attempt_answers` with cascading foreign keys.
2. **Domain & Application (`sirh-module-internal-life`)**:
   - `QuizQuestionType`, `OnboardingQuiz` (publishability invariant validator: `>= 1` question, `>= 2` choices, `>= 1` correct choice, exact 1 correct choice for `SINGLE_CHOICE`), `OnboardingQuizAttempt`.
   - `QuizDtos` enforcing structural zero-leakage (`AttemptChoiceDto` omits `isCorrect`; `QuizChoiceResponse` hides `isCorrect` and `explanation` unless `quizzes:write`).
   - `OnboardingQuizService` implementing all 9 use cases, optimistic locking (`rowVersion` -> `409`), ABAC `AttemptOwner` (`403`), single-submit enforcement (`409`), and exact server-side set grading.
3. **Infrastructure & Presentation**:
   - JPA entities (`FetchType.LAZY`, `CascadeType.ALL`, `orphanRemoval = true`), Spring Data repositories, port adapters, `InternalLifeModuleConfiguration` bean wiring, and `OnboardingQuizEndpoint` (`/api/v1/onboarding-quizzes`).
4. **Tests & API Collection**:
   - Unit tests: `OnboardingQuizServiceTest`
   - Integration tests (Testcontainers MariaDB): `OnboardingQuizzesIT`
   - HTTP requests `#41`–`#45` in `sirh-api/sirh.http`.

## Next Sprint
- **Sprint 6 (`v1.0.0` — 8 pts, `US-033` & `US-034`)**: Cloud Readiness (`AzureBlobFileStorageService` + Azurite integration tests) & Final Security Audit / Release 1.0.0.
