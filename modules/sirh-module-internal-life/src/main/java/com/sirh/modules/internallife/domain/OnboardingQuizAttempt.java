package com.sirh.modules.internallife.domain;

import com.sirh.buildingblocks.domain.AuditableEntity;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class OnboardingQuizAttempt extends AuditableEntity {

    private final UUID quizId;
    private final UUID employeeId;
    private final Instant startedAtUtc;
    private Instant submittedAtUtc;
    private int totalQuestions;
    private Integer correctAnswers;
    private Double scorePercent;
    private Boolean passed;
    private List<AttemptAnswer> answers;

    public record AttemptAnswer(UUID id, UUID questionId, List<UUID> selectedChoiceIds, boolean correct) {
        public AttemptAnswer {
            Objects.requireNonNull(id, "answer id must not be null");
            Objects.requireNonNull(questionId, "questionId must not be null");
            selectedChoiceIds = selectedChoiceIds == null ? List.of() : List.copyOf(selectedChoiceIds);
        }
    }

    private OnboardingQuizAttempt(
            UUID id,
            UUID quizId,
            UUID employeeId,
            Instant startedAtUtc,
            Instant submittedAtUtc,
            int totalQuestions,
            Integer correctAnswers,
            Double scorePercent,
            Boolean passed,
            List<AttemptAnswer> answers,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        super(id, createdAtUtc, createdBy, updatedAtUtc, updatedBy, version);
        this.quizId = Objects.requireNonNull(quizId, "quizId must not be null");
        this.employeeId = Objects.requireNonNull(employeeId, "employeeId must not be null");
        this.startedAtUtc = Objects.requireNonNull(startedAtUtc, "startedAtUtc must not be null");
        this.submittedAtUtc = submittedAtUtc;
        this.totalQuestions = totalQuestions;
        this.correctAnswers = correctAnswers;
        this.scorePercent = scorePercent;
        this.passed = passed;
        this.answers = answers == null ? List.of() : List.copyOf(answers);
    }

    public static OnboardingQuizAttempt start(UUID quizId, UUID employeeId, int totalQuestions, Instant startedAtUtc) {
        return new OnboardingQuizAttempt(
                UuidV7Generator.nextId(),
                quizId,
                employeeId,
                startedAtUtc,
                null,
                totalQuestions,
                null,
                null,
                null,
                List.of(),
                null,
                null,
                null,
                null,
                0L);
    }

    public static OnboardingQuizAttempt reconstitute(
            UUID id,
            UUID quizId,
            UUID employeeId,
            Instant startedAtUtc,
            Instant submittedAtUtc,
            int totalQuestions,
            Integer correctAnswers,
            Double scorePercent,
            Boolean passed,
            List<AttemptAnswer> answers,
            Instant createdAtUtc,
            String createdBy,
            Instant updatedAtUtc,
            String updatedBy,
            long version) {
        return new OnboardingQuizAttempt(
                id,
                quizId,
                employeeId,
                startedAtUtc,
                submittedAtUtc,
                totalQuestions,
                correctAnswers,
                scorePercent,
                passed,
                answers,
                createdAtUtc,
                createdBy,
                updatedAtUtc,
                updatedBy,
                version);
    }

    public boolean isSubmitted() {
        return submittedAtUtc != null;
    }

    public void submit(
            Instant submittedAtUtc,
            int totalQuestions,
            int correctAnswers,
            double scorePercent,
            boolean passed,
            List<AttemptAnswer> answers) {
        this.submittedAtUtc = Objects.requireNonNull(submittedAtUtc, "submittedAtUtc must not be null");
        this.totalQuestions = totalQuestions;
        this.correctAnswers = correctAnswers;
        this.scorePercent = scorePercent;
        this.passed = passed;
        this.answers = answers == null ? List.of() : List.copyOf(answers);
    }

    public UUID getQuizId() {
        return quizId;
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public Instant getStartedAtUtc() {
        return startedAtUtc;
    }

    public Instant getSubmittedAtUtc() {
        return submittedAtUtc;
    }

    public int getTotalQuestions() {
        return totalQuestions;
    }

    public Integer getCorrectAnswers() {
        return correctAnswers;
    }

    public Double getScorePercent() {
        return scorePercent;
    }

    public Boolean getPassed() {
        return passed;
    }

    public List<AttemptAnswer> getAnswers() {
        return answers;
    }
}
