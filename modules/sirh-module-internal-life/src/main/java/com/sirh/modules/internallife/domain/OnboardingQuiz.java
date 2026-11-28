package com.sirh.modules.internallife.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.DomainError;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class OnboardingQuiz extends AuditableEntity {

    private UUID companyId;
    private String title;
    private String description;
    private int passingScorePercent;
    private boolean published;
    private Instant publishedAtUtc;
    private List<QuizQuestion> questions;

    public record QuizChoice(UUID id, String label, boolean correct, int displayOrder) {
        public QuizChoice {
            Objects.requireNonNull(id, "choice id must not be null");
            label = requireNonBlank(label, "choice label");
        }
    }

    public record QuizQuestion(
            UUID id,
            QuizQuestionType questionType,
            String prompt,
            String explanation,
            int displayOrder,
            List<QuizChoice> choices) {
        public QuizQuestion {
            Objects.requireNonNull(id, "question id must not be null");
            Objects.requireNonNull(questionType, "questionType must not be null");
            prompt = requireNonBlank(prompt, "question prompt");
            explanation = normalizeNullable(explanation);
            choices = choices == null ? List.of() : List.copyOf(choices);
        }
    }

    private OnboardingQuiz(
            UUID id,
            UUID companyId,
            String title,
            String description,
            int passingScorePercent,
            boolean published,
            Instant publishedAtUtc,
            List<QuizQuestion> questions,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.companyId = companyId;
        this.title = requireNonBlank(title, "title");
        this.description = normalizeNullable(description);
        this.passingScorePercent = passingScorePercent;
        this.published = published;
        this.publishedAtUtc = publishedAtUtc;
        this.questions = questions == null ? List.of() : List.copyOf(questions);
    }

    public static OnboardingQuiz create(
            UUID companyId,
            String title,
            String description,
            int passingScorePercent,
            List<QuizQuestion> questions) {
        return new OnboardingQuiz(
                UuidV7Generator.nextId(),
                companyId,
                title,
                description,
                passingScorePercent,
                false,
                null,
                questions,
                null,
                null,
                null,
                null,
                0L);
    }

    public static OnboardingQuiz reconstitute(
            UUID id,
            UUID companyId,
            String title,
            String description,
            int passingScorePercent,
            boolean published,
            Instant publishedAtUtc,
            List<QuizQuestion> questions,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new OnboardingQuiz(
                id,
                companyId,
                title,
                description,
                passingScorePercent,
                published,
                publishedAtUtc,
                questions,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public void update(
            UUID companyId,
            String title,
            String description,
            int passingScorePercent,
            List<QuizQuestion> questions) {
        this.companyId = companyId;
        this.title = requireNonBlank(title, "title");
        this.description = normalizeNullable(description);
        this.passingScorePercent = passingScorePercent;
        this.questions = questions == null ? List.of() : List.copyOf(questions);
    }

    public Optional<DomainError> validatePublishable() {
        if (questions.isEmpty()) {
            return Optional.of(InternalLifeErrors.quizPublishValidationFailed(
                    "Quiz must contain at least 1 question before publishing"));
        }
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestion q = questions.get(i);
            if (q.choices().size() < 2) {
                return Optional.of(InternalLifeErrors.quizPublishValidationFailed(
                        "Question #" + (i + 1) + " must contain at least 2 choices"));
            }
            long correctCount = q.choices().stream().filter(QuizChoice::correct).count();
            if (correctCount < 1) {
                return Optional.of(InternalLifeErrors.quizPublishValidationFailed(
                        "Question #" + (i + 1) + " must have at least 1 correct choice"));
            }
            if (q.questionType() == QuizQuestionType.SINGLE_CHOICE && correctCount != 1) {
                return Optional.of(InternalLifeErrors.quizPublishValidationFailed(
                        "Single-choice question #" + (i + 1) + " must have exactly 1 correct choice"));
            }
        }
        return Optional.empty();
    }

    public void publish(Instant nowUtc) {
        this.published = true;
        this.publishedAtUtc = Objects.requireNonNull(nowUtc, "nowUtc must not be null");
    }

    public void unpublish() {
        this.published = false;
        this.publishedAtUtc = null;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public int getPassingScorePercent() {
        return passingScorePercent;
    }

    public boolean isPublished() {
        return published;
    }

    public Instant getPublishedAtUtc() {
        return publishedAtUtc;
    }

    public List<QuizQuestion> getQuestions() {
        return questions;
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static String normalizeNullable(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
