package com.sirh.modules.internallife.application.service;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.buildingblocks.application.ports.OrganizationLookup;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import com.sirh.modules.internallife.application.dto.QuizDtos.AttemptChoiceDto;
import com.sirh.modules.internallife.application.dto.QuizDtos.AttemptCorrectionResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.AttemptHistoryResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.AttemptQuestionDto;
import com.sirh.modules.internallife.application.dto.QuizDtos.AttemptStartResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.CreateQuizRequest;
import com.sirh.modules.internallife.application.dto.QuizDtos.QuestionCorrectionDto;
import com.sirh.modules.internallife.application.dto.QuizDtos.QuizChoiceInput;
import com.sirh.modules.internallife.application.dto.QuizDtos.QuizChoiceResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.QuizDetailResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.QuizQuestionInput;
import com.sirh.modules.internallife.application.dto.QuizDtos.QuizQuestionResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.QuizSummaryResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.SubmitAttemptRequest;
import com.sirh.modules.internallife.application.dto.QuizDtos.SubmittedAnswerInput;
import com.sirh.modules.internallife.application.dto.QuizDtos.UpdateQuizRequest;
import com.sirh.modules.internallife.application.ports.OnboardingQuizAttemptRepository;
import com.sirh.modules.internallife.application.ports.OnboardingQuizRepository;
import com.sirh.modules.internallife.domain.InternalLifeErrors;
import com.sirh.modules.internallife.domain.OnboardingQuiz;
import com.sirh.modules.internallife.domain.OnboardingQuiz.QuizChoice;
import com.sirh.modules.internallife.domain.OnboardingQuiz.QuizQuestion;
import com.sirh.modules.internallife.domain.OnboardingQuizAttempt;
import com.sirh.modules.internallife.domain.OnboardingQuizAttempt.AttemptAnswer;
import com.sirh.modules.internallife.domain.QuizQuestionType;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

public class OnboardingQuizService {

    public static final String PERM_READ = "quizzes:read";
    public static final String PERM_WRITE = "quizzes:write";
    public static final String PERM_TAKE = "quizzes:take";
    public static final String PERM_RESULTS_ALL = "quizzes:results:all";

    private final OnboardingQuizRepository quizRepository;
    private final OnboardingQuizAttemptRepository attemptRepository;
    private final OrganizationLookup organizationLookup;
    private final Clock clock;

    public OnboardingQuizService(
            OnboardingQuizRepository quizRepository,
            OnboardingQuizAttemptRepository attemptRepository,
            OrganizationLookup organizationLookup,
            Clock clock) {
        this.quizRepository = quizRepository;
        this.attemptRepository = attemptRepository;
        this.organizationLookup = organizationLookup;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PagedResult<QuizSummaryResponse> list(
            CurrentUser actor, UUID companyId, Boolean published, String search, PagedRequest pageRequest) {
        boolean canWrite = actor.hasPermission(PERM_WRITE);
        String q = (search == null || search.isBlank()) ? null : search.trim().toLowerCase(Locale.ROOT);

        List<QuizSummaryResponse> items = quizRepository.findAll().stream()
                .filter(quiz -> canWrite || quiz.isPublished())
                .filter(quiz -> published == null || !canWrite || quiz.isPublished() == published)
                .filter(quiz ->
                        companyId == null || quiz.getCompanyId() == null || companyId.equals(quiz.getCompanyId()))
                .filter(quiz -> q == null || matchesSearch(quiz, q))
                .sorted(Comparator.comparing(
                                OnboardingQuiz::getCreatedAtUtc, Comparator.nullsLast(Comparator.naturalOrder()))
                        .reversed())
                .map(OnboardingQuizService::toSummary)
                .toList();

        return paginate(items, pageRequest);
    }

    @Transactional(readOnly = true)
    public QuizDetailResponse getById(CurrentUser actor, UUID id) {
        OnboardingQuiz quiz = findQuizOrThrow(id);
        boolean includeSolutions = actor.hasPermission(PERM_WRITE);
        if (!includeSolutions && !quiz.isPublished()) {
            throw new DomainException(InternalLifeErrors.quizNotFound());
        }
        return toDetail(quiz, includeSolutions);
    }

    @Transactional
    public QuizDetailResponse create(CreateQuizRequest req) {
        validateCompanyAndScore(req.companyId(), req.passingScorePercent());
        List<QuizQuestion> questions = toDomainQuestions(req.questions());
        OnboardingQuiz quiz = OnboardingQuiz.create(
                req.companyId(), req.title(), req.description(), req.passingScorePercent(), questions);
        return toDetail(quizRepository.save(quiz), true);
    }

    @Transactional
    public QuizDetailResponse update(UUID id, UpdateQuizRequest req) {
        OnboardingQuiz quiz = findQuizOrThrow(id);
        if (quiz.getVersion() != req.rowVersion()) {
            throw new DomainException(InternalLifeErrors.versionConflict());
        }
        validateCompanyAndScore(req.companyId(), req.passingScorePercent());
        List<QuizQuestion> questions = toDomainQuestions(req.questions());
        quiz.update(req.companyId(), req.title(), req.description(), req.passingScorePercent(), questions);
        if (quiz.isPublished()) {
            quiz.validatePublishable().ifPresent(err -> {
                throw new DomainException(err);
            });
        }
        return toDetail(quizRepository.save(quiz), true);
    }

    @Transactional
    public QuizDetailResponse setPublished(UUID id, boolean published) {
        OnboardingQuiz quiz = findQuizOrThrow(id);
        if (published) {
            quiz.validatePublishable().ifPresent(err -> {
                throw new DomainException(err);
            });
            quiz.publish(clock.instant());
        } else {
            quiz.unpublish();
        }
        return toDetail(quizRepository.save(quiz), true);
    }

    @Transactional
    public void delete(UUID id) {
        findQuizOrThrow(id);
        quizRepository.deleteById(id);
    }

    @Transactional
    public AttemptStartResponse startAttempt(CurrentUser actor, UUID quizId) {
        if (actor.employeeId() == null) {
            throw new DomainException(InternalLifeErrors.attemptForbidden());
        }
        OnboardingQuiz quiz = findQuizOrThrow(quizId);
        if (!quiz.isPublished()) {
            throw new DomainException(InternalLifeErrors.quizNotPublished());
        }
        OnboardingQuizAttempt attempt = OnboardingQuizAttempt.start(
                quiz.getId(), actor.employeeId(), quiz.getQuestions().size(), clock.instant());
        OnboardingQuizAttempt saved = attemptRepository.save(attempt);

        List<AttemptQuestionDto> questions = quiz.getQuestions().stream()
                .sorted(Comparator.comparingInt(QuizQuestion::displayOrder))
                .map(q -> new AttemptQuestionDto(
                        q.id(),
                        q.questionType(),
                        q.prompt(),
                        q.displayOrder(),
                        q.choices().stream()
                                .sorted(Comparator.comparingInt(QuizChoice::displayOrder))
                                .map(c -> new AttemptChoiceDto(c.id(), c.label(), c.displayOrder()))
                                .toList()))
                .toList();

        return new AttemptStartResponse(
                saved.getId(),
                quiz.getId(),
                quiz.getTitle(),
                quiz.getPassingScorePercent(),
                saved.getStartedAtUtc(),
                questions);
    }

    @Transactional
    public AttemptCorrectionResponse submitAttempt(CurrentUser actor, UUID attemptId, SubmitAttemptRequest req) {
        OnboardingQuizAttempt attempt = attemptRepository
                .findById(attemptId)
                .orElseThrow(() -> new DomainException(InternalLifeErrors.attemptNotFound()));
        if (actor.employeeId() == null || !actor.employeeId().equals(attempt.getEmployeeId())) {
            throw new DomainException(InternalLifeErrors.attemptForbidden());
        }
        if (attempt.isSubmitted()) {
            throw new DomainException(InternalLifeErrors.attemptAlreadySubmitted());
        }

        OnboardingQuiz quiz = findQuizOrThrow(attempt.getQuizId());
        Map<UUID, QuizQuestion> questionById =
                quiz.getQuestions().stream().collect(Collectors.toMap(QuizQuestion::id, q -> q));

        Map<UUID, List<UUID>> submittedByQuestion = new HashMap<>();
        for (SubmittedAnswerInput input : req.answers()) {
            QuizQuestion question = questionById.get(input.questionId());
            if (question == null) {
                throw new DomainException(InternalLifeErrors.invalidAttemptSubmission(
                        "Question does not belong to this quiz: " + input.questionId()));
            }
            if (submittedByQuestion.containsKey(input.questionId())) {
                throw new DomainException(InternalLifeErrors.invalidAttemptSubmission(
                        "Duplicate answer submitted for question: " + input.questionId()));
            }
            Set<UUID> validChoiceIds =
                    question.choices().stream().map(QuizChoice::id).collect(Collectors.toSet());
            List<UUID> distinctSelected =
                    input.selectedChoiceIds().stream().distinct().toList();
            for (UUID choiceId : distinctSelected) {
                if (!validChoiceIds.contains(choiceId)) {
                    throw new DomainException(InternalLifeErrors.invalidAttemptSubmission(
                            "Choice does not belong to question " + input.questionId() + ": " + choiceId));
                }
            }
            if (question.questionType() == QuizQuestionType.SINGLE_CHOICE && distinctSelected.size() > 1) {
                throw new DomainException(InternalLifeErrors.invalidAttemptSubmission(
                        "Single-choice question accepts at most 1 choice: " + input.questionId()));
            }
            submittedByQuestion.put(input.questionId(), distinctSelected);
        }

        List<QuizQuestion> orderedQuestions = quiz.getQuestions().stream()
                .sorted(Comparator.comparingInt(QuizQuestion::displayOrder))
                .toList();
        int totalQuestions = orderedQuestions.size();
        int correctCount = 0;
        List<AttemptAnswer> persistedAnswers = new ArrayList<>();
        List<QuestionCorrectionDto> corrections = new ArrayList<>();

        for (QuizQuestion q : orderedQuestions) {
            List<UUID> selected = submittedByQuestion.getOrDefault(q.id(), List.of());
            List<UUID> correctChoiceIds = q.choices().stream()
                    .filter(QuizChoice::correct)
                    .map(QuizChoice::id)
                    .toList();
            boolean isCorrect =
                    !correctChoiceIds.isEmpty() && new HashSet<>(selected).equals(new HashSet<>(correctChoiceIds));
            if (isCorrect) {
                correctCount++;
            }
            persistedAnswers.add(new AttemptAnswer(UuidV7Generator.nextId(), q.id(), selected, isCorrect));
            corrections.add(new QuestionCorrectionDto(
                    q.id(), q.prompt(), q.explanation(), selected, correctChoiceIds, isCorrect));
        }

        double scorePercent = totalQuestions == 0 ? 0.0 : Math.round((correctCount * 10000.0) / totalQuestions) / 100.0;
        boolean passed = scorePercent >= quiz.getPassingScorePercent();
        Instant submittedAtUtc = clock.instant();

        attempt.submit(submittedAtUtc, totalQuestions, correctCount, scorePercent, passed, persistedAnswers);
        attemptRepository.save(attempt);

        return new AttemptCorrectionResponse(
                attempt.getId(),
                quiz.getId(),
                attempt.getStartedAtUtc(),
                submittedAtUtc,
                totalQuestions,
                correctCount,
                scorePercent,
                quiz.getPassingScorePercent(),
                passed,
                corrections);
    }

    @Transactional(readOnly = true)
    public PagedResult<AttemptHistoryResponse> listAttempts(CurrentUser actor, UUID quizId, PagedRequest pageRequest) {
        findQuizOrThrow(quizId);
        boolean canSeeAll = actor.hasPermission(PERM_RESULTS_ALL);
        List<OnboardingQuizAttempt> source;
        if (canSeeAll) {
            source = attemptRepository.findByQuizId(quizId);
        } else {
            if (actor.employeeId() == null) {
                return PagedResult.of(List.of(), pageRequest.page(), pageRequest.pageSize(), 0);
            }
            source = attemptRepository.findByQuizIdAndEmployeeId(quizId, actor.employeeId());
        }

        List<AttemptHistoryResponse> items = source.stream()
                .sorted(Comparator.comparing(OnboardingQuizAttempt::getStartedAtUtc)
                        .reversed())
                .map(a -> new AttemptHistoryResponse(
                        a.getId(),
                        a.getQuizId(),
                        a.getEmployeeId(),
                        a.getStartedAtUtc(),
                        a.getSubmittedAtUtc(),
                        a.getTotalQuestions(),
                        a.getCorrectAnswers(),
                        a.getScorePercent(),
                        a.getPassed()))
                .toList();

        return paginate(items, pageRequest);
    }

    private OnboardingQuiz findQuizOrThrow(UUID id) {
        return quizRepository.findById(id).orElseThrow(() -> new DomainException(InternalLifeErrors.quizNotFound()));
    }

    private void validateCompanyAndScore(UUID companyId, int passingScorePercent) {
        if (passingScorePercent < 0 || passingScorePercent > 100) {
            throw new DomainException(InternalLifeErrors.invalidPassingScore());
        }
        if (companyId != null && organizationLookup.findCompanyById(companyId).isEmpty()) {
            throw new DomainException(InternalLifeErrors.companyNotFound());
        }
    }

    private static List<QuizQuestion> toDomainQuestions(List<QuizQuestionInput> inputs) {
        if (inputs == null) {
            return List.of();
        }
        List<QuizQuestion> result = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            QuizQuestionInput qi = inputs.get(i);
            List<QuizChoice> choices = new ArrayList<>();
            List<QuizChoiceInput> choiceInputs = qi.choices() == null ? List.of() : qi.choices();
            for (int j = 0; j < choiceInputs.size(); j++) {
                QuizChoiceInput ci = choiceInputs.get(j);
                choices.add(new QuizChoice(UuidV7Generator.nextId(), ci.label(), ci.isCorrect(), ci.displayOrder()));
            }
            result.add(new QuizQuestion(
                    UuidV7Generator.nextId(),
                    qi.questionType(),
                    qi.prompt(),
                    qi.explanation(),
                    qi.displayOrder(),
                    choices));
        }
        return result;
    }

    private static boolean matchesSearch(OnboardingQuiz q, String term) {
        if (q.getTitle().toLowerCase(Locale.ROOT).contains(term)) {
            return true;
        }
        return q.getDescription() != null
                && q.getDescription().toLowerCase(Locale.ROOT).contains(term);
    }

    private static QuizSummaryResponse toSummary(OnboardingQuiz q) {
        return new QuizSummaryResponse(
                q.getId(),
                q.getCompanyId(),
                q.getTitle(),
                q.getDescription(),
                q.getPassingScorePercent(),
                q.isPublished(),
                q.getPublishedAtUtc(),
                q.getQuestions().size(),
                q.getCreatedAtUtc(),
                q.getUpdatedAtUtc(),
                q.getVersion());
    }

    private static QuizDetailResponse toDetail(OnboardingQuiz q, boolean includeSolutions) {
        List<QuizQuestionResponse> questions = q.getQuestions().stream()
                .sorted(Comparator.comparingInt(QuizQuestion::displayOrder))
                .map(question -> new QuizQuestionResponse(
                        question.id(),
                        question.questionType(),
                        question.prompt(),
                        includeSolutions ? question.explanation() : null,
                        question.displayOrder(),
                        question.choices().stream()
                                .sorted(Comparator.comparingInt(QuizChoice::displayOrder))
                                .map(c -> new QuizChoiceResponse(
                                        c.id(), c.label(), includeSolutions ? c.correct() : null, c.displayOrder()))
                                .toList()))
                .toList();
        return new QuizDetailResponse(
                q.getId(),
                q.getCompanyId(),
                q.getTitle(),
                q.getDescription(),
                q.getPassingScorePercent(),
                q.isPublished(),
                q.getPublishedAtUtc(),
                questions,
                q.getCreatedAtUtc(),
                q.getUpdatedAtUtc(),
                q.getVersion());
    }

    private static <T> PagedResult<T> paginate(List<T> items, PagedRequest req) {
        int total = items.size();
        int from = Math.min((req.page() - 1) * req.pageSize(), total);
        int to = Math.min(from + req.pageSize(), total);
        return PagedResult.of(items.subList(from, to), req.page(), req.pageSize(), total);
    }
}
