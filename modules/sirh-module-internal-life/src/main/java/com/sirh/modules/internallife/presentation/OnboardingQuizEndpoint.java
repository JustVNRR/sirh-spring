package com.sirh.modules.internallife.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.internallife.application.dto.QuizDtos.AttemptCorrectionResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.AttemptHistoryResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.AttemptStartResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.CreateQuizRequest;
import com.sirh.modules.internallife.application.dto.QuizDtos.PublishQuizRequest;
import com.sirh.modules.internallife.application.dto.QuizDtos.QuizDetailResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.QuizSummaryResponse;
import com.sirh.modules.internallife.application.dto.QuizDtos.SubmitAttemptRequest;
import com.sirh.modules.internallife.application.dto.QuizDtos.UpdateQuizRequest;
import com.sirh.modules.internallife.application.service.OnboardingQuizService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/onboarding-quizzes")
@Tag(name = "Onboarding Quizzes", description = "Structured onboarding questionnaires with server-side grading")
public class OnboardingQuizEndpoint {

    private final OnboardingQuizService service;
    private final CurrentUserProvider currentUserProvider;

    public OnboardingQuizEndpoint(OnboardingQuizService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('quizzes:read', 'quizzes:write')")
    public PagedResult<QuizSummaryResponse> list(
            @RequestParam(required = false) UUID companyId,
            @RequestParam(required = false) Boolean published,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return service.list(
                currentUserProvider.getRequiredCurrentUser(),
                companyId,
                published,
                search,
                PagedRequest.of(page, pageSize));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('quizzes:read', 'quizzes:write')")
    public QuizDetailResponse getById(@PathVariable UUID id) {
        return service.getById(currentUserProvider.getRequiredCurrentUser(), id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('quizzes:write')")
    public ResponseEntity<QuizDetailResponse> create(@Valid @RequestBody CreateQuizRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('quizzes:write')")
    public QuizDetailResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateQuizRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('quizzes:write')")
    public QuizDetailResponse publish(@PathVariable UUID id, @RequestBody PublishQuizRequest request) {
        return service.setPublished(id, request.published());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('quizzes:write')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/attempts")
    @PreAuthorize("hasAuthority('quizzes:take')")
    public ResponseEntity<AttemptStartResponse> startAttempt(@PathVariable UUID id) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.startAttempt(currentUserProvider.getRequiredCurrentUser(), id));
    }

    @PostMapping("/attempts/{attemptId}/submit")
    @PreAuthorize("hasAuthority('quizzes:take')")
    public AttemptCorrectionResponse submitAttempt(
            @PathVariable UUID attemptId, @Valid @RequestBody SubmitAttemptRequest request) {
        return service.submitAttempt(currentUserProvider.getRequiredCurrentUser(), attemptId, request);
    }

    @GetMapping("/{id}/attempts")
    @PreAuthorize("hasAnyAuthority('quizzes:results:all', 'quizzes:take', 'quizzes:read')")
    public PagedResult<AttemptHistoryResponse> listAttempts(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return service.listAttempts(
                currentUserProvider.getRequiredCurrentUser(), id, PagedRequest.of(page, pageSize));
    }
}
