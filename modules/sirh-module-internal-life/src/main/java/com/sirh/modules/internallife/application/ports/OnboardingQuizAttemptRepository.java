package com.sirh.modules.internallife.application.ports;

import com.sirh.modules.internallife.domain.OnboardingQuizAttempt;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OnboardingQuizAttemptRepository {

    Optional<OnboardingQuizAttempt> findById(UUID id);

    List<OnboardingQuizAttempt> findByQuizId(UUID quizId);

    List<OnboardingQuizAttempt> findByQuizIdAndEmployeeId(UUID quizId, UUID employeeId);

    OnboardingQuizAttempt save(OnboardingQuizAttempt attempt);
}
