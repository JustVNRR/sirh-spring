package com.sirh.modules.internallife.application.ports;

import com.sirh.modules.internallife.domain.OnboardingQuiz;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OnboardingQuizRepository {

    Optional<OnboardingQuiz> findById(UUID id);

    List<OnboardingQuiz> findAll();

    OnboardingQuiz save(OnboardingQuiz quiz);

    void deleteById(UUID id);
}
