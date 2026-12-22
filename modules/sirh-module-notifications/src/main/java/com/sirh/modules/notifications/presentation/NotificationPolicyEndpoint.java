package com.sirh.modules.notifications.presentation;

import com.sirh.modules.notifications.application.dto.NotificationPolicyDtos.NotificationPolicyDto;
import com.sirh.modules.notifications.application.dto.NotificationPolicyDtos.UpdateNotificationPolicyRequest;
import com.sirh.modules.notifications.application.service.NotificationPolicyService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notification-policies")
@Tag(name = "Notification Policies", description = "Configurable notification rules, thresholds, channels and roles")
public class NotificationPolicyEndpoint {

    private final NotificationPolicyService service;

    public NotificationPolicyEndpoint(NotificationPolicyService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('notifications:manage')")
    public List<NotificationPolicyDto> list() {
        return service.listAll();
    }

    @GetMapping("/{eventType}")
    @PreAuthorize("hasAuthority('notifications:manage')")
    public NotificationPolicyDto getByEventType(@PathVariable String eventType) {
        return service.getByEventType(eventType);
    }

    @PutMapping("/{eventType}")
    @PreAuthorize("hasAuthority('notifications:manage')")
    public NotificationPolicyDto update(
            @PathVariable String eventType, @RequestBody UpdateNotificationPolicyRequest request) {
        return service.update(eventType, request);
    }
}
