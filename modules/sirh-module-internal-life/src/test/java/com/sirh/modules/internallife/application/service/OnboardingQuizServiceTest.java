package com.sirh.modules.internallife.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.modules.internallife.application.dto.QuizDtos.AttemptCorrectionResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.AttemptStartResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.QuizDetailResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.SubmitAttemptRequest;
import com.sirh.modules.internallife.application.dto.QuizDtos.SubmittedAnswerInput;
import com.sirh.modules.internallife.application.ports.OnboardingQuizAttemptRepository;
import com.sirh.modules.internallife.application.ports.OnboardingQuizRepository;
import com.sirh.modules.internallife.domain.OnboardingQuiz;
import com.sirh.modules.internallife.domain.OnboardingQuiz.QuizChoice;
import com.sirh.modules.internallife.domain.OnboardingQuiz.QuizQuestion;
import com.sirh.modules.internallife.domain.OnboardingQuizAttempt;
import com.sirh.modules.internallife.domain.QuizQuestionType;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OnboardingQuizServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void publishValidationRejectsEmptyQuestionsInvalidChoicesAndMultiCorrectSingleChoice() {
        OnboardingQuizRepository quizRepo = mock(OnboardingQuizRepository.class);
        OnboardingQuizAttemptRepository attemptRepo = mock(OnboardingQuizAttemptRepository.class);
        OrganizationLookup org = mock(OrganizationLookup.class);
        OnboardingQuizService service = new OnboardingQuizService(quizRepo, attemptRepo, org, FIXED_CLOCK);

        // 0 questions
        OnboardingQuiz emptyQuiz = OnboardingQuiz.create(null, "Empty", null, 70, List.of());
        when(quizRepo.findById(emptyQuiz.getId())).thenReturn(Optional.of(emptyQuiz));
        assertThatThrownBy(() -> service.setPublished(emptyQuiz.getId(), true))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("at least 1 question");

        // < 2 choices
        OnboardingQuiz oneChoiceQuiz = OnboardingQuiz.create(
                null,
                "OneChoice",
                null,
                70,
                List.of(new QuizQuestion(
                        UUID.randomUUID(),
                        QuizQuestionType.SINGLE_CHOICE,
                        "Q1",
                        null,
                        1,
                        List.of(new QuizChoice(UUID.randomUUID(), "Only", true, 1)))));
        when(quizRepo.findById(oneChoiceQuiz.getId())).thenReturn(Optional.of(oneChoiceQuiz));
        assertThatThrownBy(() -> service.setPublished(oneChoiceQuiz.getId(), true))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("at least 2 choices");

        // 0 correct choices
        OnboardingQuiz zeroCorrect = OnboardingQuiz.create(
                null,
                "NoCorrect",
                null,
                70,
                List.of(new QuizQuestion(
                        UUID.randomUUID(),
                        QuizQuestionType.MULTIPLE_CHOICE,
                        "Q1",
                        null,
                        1,
                        List.of(
                                new QuizChoice(UUID.randomUUID(), "A", false, 1),
                                new QuizChoice(UUID.randomUUID(), "B", false, 2)))));
        when(quizRepo.findById(zeroCorrect.getId())).thenReturn(Optional.of(zeroCorrect));
        assertThatThrownBy(() -> service.setPublished(zeroCorrect.getId(), true))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("at least 1 correct choice");

        // SINGLE_CHOICE with 2 correct choices
        OnboardingQuiz invalidSingle = OnboardingQuiz.create(
                null,
                "BadSingle",
                null,
                70,
                List.of(new QuizQuestion(
                        UUID.randomUUID(),
                        QuizQuestionType.SINGLE_CHOICE,
                        "Q1",
                        null,
                        1,
                        List.of(
                                new QuizChoice(UUID.randomUUID(), "A", true, 1),
                                new QuizChoice(UUID.randomUUID(), "B", true, 2)))));
        when(quizRepo.findById(invalidSingle.getId())).thenReturn(Optional.of(invalidSingle));
        assertThatThrownBy(() -> service.setPublished(invalidSingle.getId(), true))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("exactly 1 correct choice");
    }

    @Test
    void enforcesNoAnswerLeakageAbacOwnerSingleSubmitAndExactServerSideGrading() {
        OnboardingQuizRepository quizRepo = mock(OnboardingQuizRepository.class);
        OnboardingQuizAttemptRepository attemptRepo = mock(OnboardingQuizAttemptRepository.class);
        OrganizationLookup org = mock(OrganizationLookup.class);
        when(quizRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(attemptRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        OnboardingQuizService service = new OnboardingQuizService(quizRepo, attemptRepo, org, FIXED_CLOCK);

        UUID c1Ok = UUID.randomUUID();
        UUID c1Ko = UUID.randomUUID();
        UUID q1Id = UUID.randomUUID();
        UUID c2Ok1 = UUID.randomUUID();
        UUID c2Ok2 = UUID.randomUUID();
        UUID c2Ko = UUID.randomUUID();
        UUID q2Id = UUID.randomUUID();

        OnboardingQuiz quiz = OnboardingQuiz.create(
                null,
                "Sécurité & Onboarding",
                "Règles essentielles",
                50,
                List.of(
                        new QuizQuestion(
                                q1Id,
                                QuizQuestionType.SINGLE_CHOICE,
                                "Numéro d'urgence européen ?",
                                "Le 112 est le numéro d'urgence européen.",
                                1,
                                List.of(
                                        new QuizChoice(c1Ok, "112", true, 1),
                                        new QuizChoice(c1Ko, "999", false, 2))),
                        new QuizQuestion(
                                q2Id,
                                QuizQuestionType.MULTIPLE_CHOICE,
                                "Outils de sécurité requis ?",
                                "MFA et gestionnaire de mots de passe sont obligatoires.",
                                2,
                                List.of(
                                        new QuizChoice(c2Ok1, "MFA", true, 1),
                                        new QuizChoice(c2Ok2, "Password Manager", true, 2),
                                        new QuizChoice(c2Ko, "Post-it", false, 3)))));
        when(quizRepo.findById(quiz.getId())).thenReturn(Optional.of(quiz));

        CurrentUser employee = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "emp@nova.fr",
                Set.of("EMPLOYEE"),
                Set.of("quizzes:read", "quizzes:take"));
        CurrentUser otherEmployee = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "other@nova.fr",
                Set.of("EMPLOYEE"),
                Set.of("quizzes:read", "quizzes:take"));
        CurrentUser hr = new CurrentUser(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "hr@nova.fr",
                Set.of("HR"),
                Set.of("quizzes:read", "quizzes:write", "quizzes:results:all"));

        // Unpublished quiz cannot be started
        assertThatThrownBy(() -> service.startAttempt(employee, quiz.getId()))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("published");

        // Publish quiz
        service.setPublished(quiz.getId(), true);

        // Employee gets detail WITHOUT isCorrect or explanation
        QuizDetailResponse empDetail = service.getById(employee, quiz.getId());
        assertThat(empDetail.questions().get(0).explanation()).isNull();
        assertThat(empDetail.questions().get(0).choices().get(0).isCorrect()).isNull();

        // HR gets detail WITH isCorrect and explanation
        QuizDetailResponse hrDetail = service.getById(hr, quiz.getId());
        assertThat(hrDetail.questions().get(0).explanation()).isNotNull();
        assertThat(hrDetail.questions().get(0).choices().get(0).isCorrect()).isTrue();

        // Start attempt -> structurally omits isCorrect
        AttemptStartResponse started = service.startAttempt(employee, quiz.getId());
        OnboardingQuizAttempt attempt = OnboardingQuizAttempt.start(
                quiz.getId(), employee.employeeId(), 2, FIXED_CLOCK.instant());
        when(attemptRepo.findById(started.attemptId())).thenReturn(Optional.of(attempt));

        // Cross-user submission blocked (403)
        SubmitAttemptRequest validSubmission = new SubmitAttemptRequest(List.of(
                new SubmittedAnswerInput(q1Id, List.of(c1Ok)),
                new SubmittedAnswerInput(q2Id, List.of(c2Ok1, c2Ok2))));
        assertThatThrownBy(() -> service.submitAttempt(otherEmployee, started.attemptId(), validSubmission))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("not authorized");

        // SINGLE_CHOICE with 2 selected choices blocked (400)
        SubmitAttemptRequest badSingle = new SubmitAttemptRequest(
                List.of(new SubmittedAnswerInput(q1Id, List.of(c1Ok, c1Ko))));
        assertThatThrownBy(() -> service.submitAttempt(employee, started.attemptId(), badSingle))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("at most 1 choice");

        // Valid submission computes exact score and returns full correction
        AttemptCorrectionResponse result = service.submitAttempt(employee, started.attemptId(), validSubmission);
        assertThat(result.scorePercent()).isEqualTo(100.0);
        assertThat(result.correctAnswers()).isEqualTo(2);
        assertThat(result.passed()).isTrue();
        assertThat(result.corrections()).hasSize(2);
        assertThat(result.corrections().get(0).explanation()).contains("112");

        // Re-submission rejected (409)
        assertThatThrownBy(() -> service.submitAttempt(employee, started.attemptId(), validSubmission))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("already been submitted");
    }
}
