package com.sirh.modules.internallife.infrastructure.persistence.entity;

import com.sirh.buildingblocks.infrastructure.persistence.BaseAuditableJpaEntity;
import com.sirh.modules.internallife.domain.StaffRepresentativeRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "staff_representatives", catalog = "sirh_internal_life")
public class StaffRepresentativeJpaEntity extends BaseAuditableJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "company_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID companyId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "employee_id", length = 36, columnDefinition = "CHAR(36)")
    private UUID employeeId;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "email", nullable = false, length = 255)
    private String email;

    @Column(name = "phone", length = 50)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 50)
    private StaffRepresentativeRole role;

    @Column(name = "harassment_advisor", nullable = false)
    private boolean harassmentAdvisor;

    @Column(name = "mandate_start_date")
    private LocalDate mandateStartDate;

    @Column(name = "mandate_end_date")
    private LocalDate mandateEndDate;

    @Column(name = "notes", length = 1000)
    private String notes;

    public StaffRepresentativeJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getCompanyId() {
        return companyId;
    }

    public void setCompanyId(UUID companyId) {
        this.companyId = companyId;
    }

    public UUID getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(UUID employeeId) {
        this.employeeId = employeeId;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public StaffRepresentativeRole getRole() {
        return role;
    }

    public void setRole(StaffRepresentativeRole role) {
        this.role = role;
    }

    public boolean isHarassmentAdvisor() {
        return harassmentAdvisor;
    }

    public void setHarassmentAdvisor(boolean harassmentAdvisor) {
        this.harassmentAdvisor = harassmentAdvisor;
    }

    public LocalDate getMandateStartDate() {
        return mandateStartDate;
    }

    public void setMandateStartDate(LocalDate mandateStartDate) {
        this.mandateStartDate = mandateStartDate;
    }

    public LocalDate getMandateEndDate() {
        return mandateEndDate;
    }

    public void setMandateEndDate(LocalDate mandateEndDate) {
        this.mandateEndDate = mandateEndDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
