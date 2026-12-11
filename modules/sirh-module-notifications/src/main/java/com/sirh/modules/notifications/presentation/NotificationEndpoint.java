package com.sirh.modules.notifications.presentation;

import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.buildingblocks.application.PagedRequest;
import com.sirh.buildingblocks.application.PagedResult;
import com.sirh.modules.notifications.application.dto.NotificationDtos.NotificationDto;
import com.sirh.modules.notifications.application.dto.NotificationDtos.UnreadCountDto;
import com.sirh.modules.notifications.application.service.NotificationService;
import com.sirh.modules.notifications.domain.NotificationCategory;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
    public PagedResult<NotificationDto> list(
            @RequestParam(required = false) Boolean isRead,
            @RequestParam(required = false) NotificationCategory category,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return service.listMine(
                currentUserProvider.requireCurrentUser(), isRead, category, PagedRequest.of(page, pageSize));
    }

    @GetMapping("/unread-count")
    @PreAuthorize("hasAuthority('notifications:read:self')")
    public UnreadCountDto unreadCount() {
        return service.countUnread(currentUserProvider.requireCurrentUser());
    }

    @PatchMapping("/{id}/read")
    @PreAuthorize("hasAuthority('notifications:write:self')")
    public ResponseEntity<Void> markAsRead(@PathVariable UUID id) {
        service.markAsRead(currentUserProvider.requireCurrentUser(), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/read-all")
    @PreAuthorize("hasAuthority('notifications:write:self')")
    public ResponseEntity<Void> markAllAsRead() {
        service.markAllAsRead(currentUserProvider.requireCurrentUser());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('notifications:write:self')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        service.delete(currentUserProvider.requireCurrentUser(), id);
        return ResponseEntity.noContent().build();
    }
}
