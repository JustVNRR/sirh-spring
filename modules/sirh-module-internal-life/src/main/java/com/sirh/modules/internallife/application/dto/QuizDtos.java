package com.sirh.modules.internallife.application.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sirh.modules.internallife.domain.QuizQuestionType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class QuizDtos {

    private QuizDtos() {}

    public record QuizChoiceInput(
            @NotBlank @Size(max = 500) String label, boolean isCorrect, int displayOrder) {}

    public record QuizQuestionInput(
            @NotNull QuizQuestionType questionType,
            @NotBlank @Size(max = 1000) String prompt,
            @Size(max = 2000) String explanation,
            int displayOrder,
            @NotNull @Valid List<QuizChoiceInput> choices) {}

    public record CreateQuizRequest(
            UUID companyId,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 2000) String description,
            @Min(0) @Max(100) int passingScorePercent,
            @Valid List<QuizQuestionInput> questions) {}

    public record UpdateQuizRequest(
            UUID companyId,
            @NotBlank @Size(max = 200) String title,
            @Size(max = 2000) String description,
            @Min(0) @Max(100) int passingScorePercent,
            @Valid List<QuizQuestionInput> questions,
            long rowVersion) {}

    public record PublishQuizRequest(boolean published) {}

    public record QuizSummaryResponse(
            UUID id,
            UUID companyId,
            String title,
            String description,
            int passingScorePercent,
            boolean published,
            Instant publishedAtUtc,
            int questionCount,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            long rowVersion) {}

    public record QuizChoiceResponse(
            UUID id,
            String label,
            @JsonInclude(JsonInclude.Include.NON_NULL) Boolean isCorrect,
            int displayOrder) {}

    public record QuizQuestionResponse(
            UUID id,
            QuizQuestionType questionType,
            String prompt,
            @JsonInclude(JsonInclude.Include.NON_NULL) String explanation,
            int displayOrder,
            List<QuizChoiceResponse> choices) {}

    public record QuizDetailResponse(
            UUID id,
            UUID companyId,
            String title,
            String description,
            int passingScorePercent,
            boolean published,
            Instant publishedAtUtc,
            List<QuizQuestionResponse> questions,
            Instant createdAtUtc,
            Instant updatedAtUtc,
            long rowVersion) {}

    /** Choice DTO for active attempts: structurally omits isCorrect to guarantee zero answer leakage. */
    public record AttemptChoiceDto(UUID id, String label, int displayOrder) {}

    public record AttemptQuestionDto(
            UUID id,
            QuizQuestionType questionType,
            String prompt,
            int displayOrder,
            List<AttemptChoiceDto> choices) {}

    public record AttemptStartResponse(
            UUID attemptId,
            UUID quizId,
            String quizTitle,
            int passingScorePercent,
            Instant startedAtUtc,
            List<AttemptQuestionDto> questions) {}

    public record SubmittedAnswerInput(@NotNull UUID questionId, @NotNull List<UUID> selectedChoiceIds) {}

    public record SubmitAttemptRequest(@NotNull @Valid List<SubmittedAnswerInput> answers) {}

    public record QuestionCorrectionDto(
            UUID questionId,
            String prompt,
            String explanation,
            List<UUID> selectedChoiceIds,
            List<UUID> correctChoiceIds,
            boolean correct) {}

    public record AttemptCorrectionResponse(
            UUID attemptId,
            UUID quizId,
            Instant startedAtUtc,
            Instant submittedAtUtc,
            int totalQuestions,
            int correctAnswers,
            double scorePercent,
            int passingScorePercent,
            boolean passed,
            List<QuestionCorrectionDto> corrections) {}

    public record AttemptHistoryResponse(
            UUID attemptId,
            UUID quizId,
            UUID employeeId,
            Instant startedAtUtc,
            Instant submittedAtUtc,
            int totalQuestions,
            Integer correctAnswers,
            Double scorePercent,
            Boolean passed) {}
}
