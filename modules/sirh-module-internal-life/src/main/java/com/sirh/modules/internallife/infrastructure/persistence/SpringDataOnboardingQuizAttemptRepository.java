package com.sirh.modules.internallife.infrastructure.persistence;

import com.sirh.modules.internallife.infrastructure.persistence.entity.OnboardingQuizAttemptJpaEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataOnboardingQuizAttemptRepository
        extends JpaRepository<OnboardingQuizAttemptJpaEntity, UUID> {

    List<OnboardingQuizAttemptJpaEntity> findByQuizId(UUID quizId);

    List<OnboardingQuizAttemptJpaEntity> findByQuizIdAndEmployeeId(UUID quizId, UUID employeeId);
}
