package com.sirh.modules.health.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.health.application.dto.HealthDtos.NotificationResponse;
import com.sirh.modules.health.application.dto.HealthDtos.UnreadCountResponse;
import com.sirh.modules.health.application.service.NotificationService;
import com.sirh.modules.health.domain.NotificationCategory;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Personal notification center with strict ABAC Self isolation")
public class NotificationEndpoint {

    private final NotificationService service;
    private final CurrentUserProvider currentUserProvider;

    public NotificationEndpoint(NotificationService service, CurrentUserProvider currentUserProvider) {
        this.service = service;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('notifications:read:self')")
    public PagedResult<NotificationResponse> list(
            @RequestParam(required = false) Boolean isRead,
            @RequestParam(required = false) NotificationCategory category,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return service.listMine(
                currentUserProvider.getRequiredCurrentUser(), isRead, category, PagedRequest.of(page, pageSize));
    }

    @GetMapping("/unread-count")
    @PreAuthorize("hasAuthority('notifications:read:self')")
    public UnreadCountResponse unreadCount() {
        return service.countUnread(currentUserProvider.getRequiredCurrentUser());
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasAuthority('notifications:write:self')")
    public ResponseEntity<Void> markAsRead(@PathVariable UUID id) {
        service.markAsRead(currentUserProvider.getRequiredCurrentUser(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/read-all")
    @PreAuthorize("hasAuthority('notifications:write:self')")
    public ResponseEntity<Void> markAllAsRead() {
        service.markAllAsRead(currentUserProvider.getRequiredCurrentUser());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('notifications:write:self')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(currentUserProvider.getRequiredCurrentUser(), id);
        return ResponseEntity.noContent().build();
    }
}
