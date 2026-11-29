package com.sirh.modules.internallife.infrastructure.persistence.entity;

import com.sirh.modules.internallife.domain.QuizQuestionType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "onboarding_quiz_questions", catalog = "sirh_internal_life")
public class QuizQuestionJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quiz_id", nullable = false)
    private OnboardingQuizJpaEntity quiz;

    @Enumerated(EnumType.STRING)
    @Column(name = "question_type", nullable = false, length = 30)
    private QuizQuestionType questionType;

    @Column(name = "prompt", nullable = false, length = 1000)
    private String prompt;

    @Column(name = "explanation", length = 2000)
    private String explanation;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("displayOrder ASC")
    private List<QuizChoiceJpaEntity> choices = new ArrayList<>();

    public QuizQuestionJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public OnboardingQuizJpaEntity getQuiz() {
        return quiz;
    }

    public void setQuiz(OnboardingQuizJpaEntity quiz) {
        this.quiz = quiz;
    }

    public QuizQuestionType getQuestionType() {
        return questionType;
    }

    public void setQuestionType(QuizQuestionType questionType) {
        this.questionType = questionType;
    }

    public String getPrompt() {
        return prompt;
    }

    public void setPrompt(String prompt) {
        this.prompt = prompt;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
    }

    public List<QuizChoiceJpaEntity> getChoices() {
        return choices;
    }

    public void replaceChoices(List<QuizChoiceJpaEntity> newChoices) {
        this.choices.clear();
        for (QuizChoiceJpaEntity c : newChoices) {
            c.setQuestion(this);
            this.choices.add(c);
        }
    }
}
