package com.sirh.modules.health.presentation;

import com.sirh.modules.health.application.dto.HealthDtos.ReminderRunSummary;
import com.sirh.modules.health.application.service.DailyRegulatoryReminderService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/health-reminders")
@Tag(name = "Notification Policies", description = "Manual trigger endpoint for regulatory health reminders")
public class HealthAdminEndpoint {

    private final DailyRegulatoryReminderService reminderService;

    public HealthAdminEndpoint(DailyRegulatoryReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @PostMapping("/run")
    @PreAuthorize("hasAuthority('notifications:manage')")
    public ReminderRunSummary runNow() {
        return reminderService.runDailyChecks();
    }
}
