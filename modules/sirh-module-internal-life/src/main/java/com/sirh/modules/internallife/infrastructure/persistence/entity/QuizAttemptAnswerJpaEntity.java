package com.sirh.modules.internallife.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "onboarding_quiz_attempt_answers", catalog = "sirh_internal_life")
public class QuizAttemptAnswerJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "attempt_id", nullable = false)
    private OnboardingQuizAttemptJpaEntity attempt;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "question_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID questionId;

    @Column(name = "selected_choice_ids", nullable = false, length = 2000)
    private String selectedChoiceIds;

    @Column(name = "is_correct", nullable = false)
    private boolean correct;

    public QuizAttemptAnswerJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public OnboardingQuizAttemptJpaEntity getAttempt() {
        return attempt;
    }

    public void setAttempt(OnboardingQuizAttemptJpaEntity attempt) {
        this.attempt = attempt;
    }

    public UUID getQuestionId() {
        return questionId;
    }

    public void setQuestionId(UUID questionId) {
        this.questionId = questionId;
    }

    public String getSelectedChoiceIds() {
        return selectedChoiceIds;
    }

    public void setSelectedChoiceIds(String selectedChoiceIds) {
        this.selectedChoiceIds = selectedChoiceIds;
    }

    public boolean isCorrect() {
        return correct;
    }

    public void setCorrect(boolean correct) {
        this.correct = correct;
    }
}
