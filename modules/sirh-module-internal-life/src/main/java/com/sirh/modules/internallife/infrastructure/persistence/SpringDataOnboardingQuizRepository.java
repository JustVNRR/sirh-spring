package com.sirh.modules.internallife.infrastructure.persistence;

import com.sirh.modules.internallife.infrastructure.persistence.entity.OnboardingQuizJpaEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataOnboardingQuizRepository extends JpaRepository<OnboardingQuizJpaEntity, UUID> {}
