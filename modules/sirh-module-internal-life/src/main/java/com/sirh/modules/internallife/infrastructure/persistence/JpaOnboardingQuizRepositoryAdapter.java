package com.sirh.modules.internallife.infrastructure.persistence;

import com.sirh.modules.internallife.application.ports.OnboardingQuizRepository;
import com.sirh.modules.internallife.domain.OnboardingQuiz;
import com.sirh.modules.internallife.domain.OnboardingQuiz.QuizChoice;
import com.sirh.modules.internallife.domain.OnboardingQuiz.QuizQuestion;
import com.sirh.modules.internallife.infrastructure.persistence.entity.OnboardingQuizJpaEntity;
import com.sirh.modules.internallife.infrastructure.persistence.entity.QuizChoiceJpaEntity;
import com.sirh.modules.internallife.infrastructure.persistence.entity.QuizQuestionJpaEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class JpaOnboardingQuizRepositoryAdapter implements OnboardingQuizRepository {

    private final SpringDataOnboardingQuizRepository springRepo;

    public JpaOnboardingQuizRepositoryAdapter(SpringDataOnboardingQuizRepository springRepo) {
        this.springRepo = springRepo;
    }

    @Override
    public Optional<OnboardingQuiz> findById(UUID id) {
        return springRepo.findById(id).map(JpaOnboardingQuizRepositoryAdapter::toDomain);
    }

    @Override
    public List<OnboardingQuiz> findAll() {
        return springRepo.findAll().stream()
                .map(JpaOnboardingQuizRepositoryAdapter::toDomain)
                .toList();
    }

    @Override
    public OnboardingQuiz save(OnboardingQuiz quiz) {
        OnboardingQuizJpaEntity entity =
                springRepo.findById(quiz.getId()).orElseGet(OnboardingQuizJpaEntity::new);
        entity.setId(quiz.getId());
        entity.setCompanyId(quiz.getCompanyId());
        entity.setTitle(quiz.getTitle());
        entity.setDescription(quiz.getDescription());
        entity.setPassingScorePercent(quiz.getPassingScorePercent());
        entity.setPublished(quiz.isPublished());
        entity.setPublishedAtUtc(quiz.getPublishedAtUtc());

        List<QuizQuestionJpaEntity> qEntities = new ArrayList<>();
        for (QuizQuestion q : quiz.getQuestions()) {
            QuizQuestionJpaEntity qe = new QuizQuestionJpaEntity();
            qe.setId(q.id());
            qe.setQuestionType(q.questionType());
            qe.setPrompt(q.prompt());
            qe.setExplanation(q.explanation());
            qe.setDisplayOrder(q.displayOrder());

            List<QuizChoiceJpaEntity> cEntities = new ArrayList<>();
            for (QuizChoice c : q.choices()) {
                QuizChoiceJpaEntity ce = new QuizChoiceJpaEntity();
                ce.setId(c.id());
                ce.setLabel(c.label());
                ce.setCorrect(c.correct());
                ce.setDisplayOrder(c.displayOrder());
                cEntities.add(ce);
            }
            qe.replaceChoices(cEntities);
            qEntities.add(qe);
        }
        entity.replaceQuestions(qEntities);
        return toDomain(springRepo.saveAndFlush(entity));
    }

    @Override
    public void deleteById(UUID id) {
        springRepo.deleteById(id);
    }

    private static OnboardingQuiz toDomain(OnboardingQuizJpaEntity e) {
        List<QuizQuestion> questions = e.getQuestions().stream()
                .map(qe -> new QuizQuestion(
                        qe.getId(),
                        qe.getQuestionType(),
                        qe.getPrompt(),
                        qe.getExplanation(),
                        qe.getDisplayOrder(),
                        qe.getChoices().stream()
                                .map(ce -> new QuizChoice(
                                        ce.getId(), ce.getLabel(), ce.isCorrect(), ce.getDisplayOrder()))
                                .toList()))
                .toList();
        return OnboardingQuiz.reconstitute(
                e.getId(),
                e.getCompanyId(),
                e.getTitle(),
                e.getDescription(),
                e.getPassingScorePercent(),
                e.isPublished(),
                e.getPublishedAtUtc(),
                questions,
                e.getCreatedAtUtc(),
                e.getCreatedBy(),
                e.getUpdatedAtUtc(),
                e.getUpdatedBy(),
                e.getVersion());
    }
}
