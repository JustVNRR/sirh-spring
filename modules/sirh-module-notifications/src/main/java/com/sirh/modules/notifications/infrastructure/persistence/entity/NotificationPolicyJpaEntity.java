package com.sirh.modules.notifications.infrastructure.persistence.entity;

import com.sirh.buildingblocks.infrastructure.persistence.BaseAuditableJpaEntity;
import com.sirh.modules.notifications.domain.NotificationCategory;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "notification_policies", catalog = "sirh_notifications")
public class NotificationPolicyJpaEntity extends BaseAuditableJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @Column(name = "event_type", nullable = false, unique = true, length = 100)
    private String eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 50)
    private NotificationCategory category;

    @Column(name = "display_name", nullable = false, length = 200)
    private String displayName;

    @Column(name = "is_enabled", nullable = false)
    private boolean enabled;

    @Column(name = "in_app_enabled", nullable = false)
    private boolean inAppEnabled;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled;

    @Column(name = "lead_days_csv", nullable = false, length = 200)
    private String leadDaysCsv;

    @Column(name = "notify_subject_employee", nullable = false)
    private boolean notifySubjectEmployee;

    @Column(name = "target_role_codes_csv", nullable = false, length = 500)
    private String targetRoleCodesCsv;

    @Column(name = "supports_lead_days", nullable = false)
    private boolean supportsLeadDays;

    @Column(name = "supports_target_roles", nullable = false)
    private boolean supportsTargetRoles;

    public NotificationPolicyJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public NotificationCategory getCategory() {
        return category;
    }

    public void setCategory(NotificationCategory category) {
        this.category = category;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isInAppEnabled() {
        return inAppEnabled;
    }

    public void setInAppEnabled(boolean inAppEnabled) {
        this.inAppEnabled = inAppEnabled;
    }

    public boolean isEmailEnabled() {
        return emailEnabled;
    }

    public void setEmailEnabled(boolean emailEnabled) {
        this.emailEnabled = emailEnabled;
    }

    public String getLeadDaysCsv() {
        return leadDaysCsv;
    }

    public void setLeadDaysCsv(String leadDaysCsv) {
        this.leadDaysCsv = leadDaysCsv;
    }

    public boolean isNotifySubjectEmployee() {
        return notifySubjectEmployee;
    }

    public void setNotifySubjectEmployee(boolean notifySubjectEmployee) {
        this.notifySubjectEmployee = notifySubjectEmployee;
    }

    public String getTargetRoleCodesCsv() {
        return targetRoleCodesCsv;
    }

    public void setTargetRoleCodesCsv(String targetRoleCodesCsv) {
        this.targetRoleCodesCsv = targetRoleCodesCsv;
    }

    public boolean isSupportsLeadDays() {
        return supportsLeadDays;
    }

    public void setSupportsLeadDays(boolean supportsLeadDays) {
        this.supportsLeadDays = supportsLeadDays;
    }

    public boolean isSupportsTargetRoles() {
        return supportsTargetRoles;
    }

    public void setSupportsTargetRoles(boolean supportsTargetRoles) {
        this.supportsTargetRoles = supportsTargetRoles;
    }
}
