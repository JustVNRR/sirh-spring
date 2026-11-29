package com.sirh.modules.internallife.infrastructure.persistence.entity;

import com.sirh.buildingblocks.infrastructure.persistence.BaseAuditableJpaEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "onboarding_quizzes", catalog = "sirh_internal_life")
public class OnboardingQuizJpaEntity extends BaseAuditableJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "company_id", length = 36, columnDefinition = "CHAR(36)")
    private UUID companyId;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", length = 2000)
    private String description;

    @Column(name = "passing_score_percent", nullable = false)
    private int passingScorePercent;

    @Column(name = "published", nullable = false)
    private boolean published;

    @Column(name = "published_at_utc")
    private Instant publishedAtUtc;

    @OneToMany(mappedBy = "quiz", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("displayOrder ASC")
    private List<QuizQuestionJpaEntity> questions = new ArrayList<>();

    public OnboardingQuizJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public void setCompanyId(UUID companyId) {
        this.companyId = companyId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getPassingScorePercent() {
        return passingScorePercent;
    }

    public void setPassingScorePercent(int passingScorePercent) {
        this.passingScorePercent = passingScorePercent;
    }

    public boolean isPublished() {
        return published;
    }

    public void setPublished(boolean published) {
        this.published = published;
    }

    public Instant getPublishedAtUtc() {
        return publishedAtUtc;
    }

    public void setPublishedAtUtc(Instant publishedAtUtc) {
        this.publishedAtUtc = publishedAtUtc;
    }

    public List<QuizQuestionJpaEntity> getQuestions() {
        return questions;
    }

    public void replaceQuestions(List<QuizQuestionJpaEntity> newQuestions) {
        this.questions.clear();
        for (QuizQuestionJpaEntity q : newQuestions) {
            q.setQuiz(this);
            this.questions.add(q);
        }
    }
}
