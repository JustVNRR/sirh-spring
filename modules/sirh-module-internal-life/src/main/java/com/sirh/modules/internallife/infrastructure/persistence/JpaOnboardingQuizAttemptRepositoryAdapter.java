package com.sirh.modules.internallife.infrastructure.persistence;

import com.sirh.modules.internallife.application.ports.OnboardingQuizAttemptRepository;
import com.sirh.modules.internallife.domain.OnboardingQuizAttempt;
import com.sirh.modules.internallife.domain.OnboardingQuizAttempt.AttemptAnswer;
import com.sirh.modules.internallife.infrastructure.persistence.entity.OnboardingQuizAttemptJpaEntity;
import com.sirh.modules.internallife.infrastructure.persistence.entity.QuizAttemptAnswerJpaEntity;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

public class JpaOnboardingQuizAttemptRepositoryAdapter implements OnboardingQuizAttemptRepository {

    private final SpringDataOnboardingQuizAttemptRepository springRepo;

    public JpaOnboardingQuizAttemptRepositoryAdapter(SpringDataOnboardingQuizAttemptRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<OnboardingQuizAttempt> findById(UUID id) {
        return springRepo.findById(id).map(JpaOnboardingQuizAttemptRepositoryAdapter::toDomain);
    }

    @Override
    public List<OnboardingQuizAttempt> findByQuizId(UUID quizId) {
        return springRepo.findByQuizId(quizId).stream()
                .map(JpaOnboardingQuizAttemptRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public List<OnboardingQuizAttempt> findByQuizIdAndEmployeeId(UUID quizId, UUID employeeId) {
        return springRepo.findByQuizIdAndEmployeeId(quizId, employeeId).stream()
                .map(JpaOnboardingQuizAttemptRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public OnboardingQuizAttempt save(OnboardingQuizAttempt attempt) {
        OnboardingQuizAttemptJpaEntity entity =
                springRepo.findById(attempt.getId()).orElseGet(OnboardingQuizAttemptJpaEntity::new);
        entity.setId(attempt.getId());
        entity.setQuizId(attempt.getQuizId());
        entity.setEmployeeId(attempt.getEmployeeId());
        entity.setStartedAtUtc(attempt.getStartedAtUtc());
        entity.setSubmittedAtUtc(attempt.getSubmittedAtUtc());
        entity.setTotalQuestions(attempt.getTotalQuestions());
        entity.setCorrectAnswers(attempt.getCorrectAnswers());
        entity.setScorePercent(attempt.getScorePercent());
        entity.setPassed(attempt.getPassed());

        List<QuizAttemptAnswerJpaEntity> answerEntities = new ArrayList<>();
        for (AttemptAnswer ans : attempt.getAnswers()) {
            QuizAttemptAnswerJpaEntity ae = new QuizAttemptAnswerJpaEntity();
            ae.setId(ans.id());
            ae.setQuestionId(ans.questionId());
            ae.setSelectedChoiceIds(ans.selectedChoiceIds().stream()
                    .map(UUID::toString)
                    .collect(Collectors.joining(",")));
            ae.setCorrect(ans.correct());
            answerEntities.add(ae);
        }
        entity.replaceAnswers(answerEntities);
        return toDomain(springRepo.saveAndFlush(entity));
    }

    private static OnboardingQuizAttempt toDomain(OnboardingQuizAttemptJpaEntity e) {
        List<AttemptAnswer> answers = e.getAnswers().stream()
                .map(ae -> new AttemptAnswer(
                        ae.getId(), ae.getQuestionId(), parseUuidList(ae.getSelectedChoiceIds()), ae.isCorrect()))
                .toList();
        return OnboardingQuizAttempt.reconstitute(
                e.getId(),
                e.getQuizId(),
                e.getEmployeeId(),
                e.getStartedAtUtc(),
                e.getSubmittedAtUtc(),
                e.getTotalQuestions(),
                e.getCorrectAnswers(),
                e.getScorePercent(),
                e.getPassed(),
                answers,
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }

    private static List<UUID> parseUuidList(String csv) {
        if (csv == null || csv.isBlank()) {
            return List.of();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(UUID::fromString)
                .toList();
    }
}
