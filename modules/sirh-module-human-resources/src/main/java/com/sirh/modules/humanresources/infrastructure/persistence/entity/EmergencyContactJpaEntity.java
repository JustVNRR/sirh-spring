package com.sirh.modules.humanresources.infrastructure.persistence.entity;

import com.sirh.buildingblocks.infrastructure.crypto.EncryptedStringAttributeConverter;
import com.sirh.buildingblocks.infrastructure.persistence.BaseAuditableJpaEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "emergency_contacts", catalog = "sirh_hr")
public class EmergencyContactJpaEntity extends BaseAuditableJpaEntity {

    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "employee_id", nullable = false, length = 36, columnDefinition = "CHAR(36)")
    private UUID employeeId;

    @Convert(converter = EncryptedStringAttributeConverter.class)
    @Column(name = "first_name", nullable = false, length = 512)
    private String firstName;

    @Convert(converter = EncryptedStringAttributeConverter.class)
    @Column(name = "last_name", nullable = false, length = 512)
    private String lastName;

    @Convert(converter = EncryptedStringAttributeConverter.class)
    @Column(name = "relationship", nullable = false, length = 512)
    private String relationship;

    @Convert(converter = EncryptedStringAttributeConverter.class)
    @Column(name = "phone_number", nullable = false, length = 512)
    private String phoneNumber;

    @Convert(converter = EncryptedStringAttributeConverter.class)
    @Column(name = "secondary_phone", length = 512)
    private String secondaryPhone;

    @Convert(converter = EncryptedStringAttributeConverter.class)
    @Column(name = "email", length = 512)
    private String email;

    public EmergencyContactJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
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

    public String getRelationship() {
        return relationship;
    }

    public void setRelationship(String relationship) {
        this.relationship = relationship;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getSecondaryPhone() {
        return secondaryPhone;
    }

    public void setSecondaryPhone(String secondaryPhone) {
        this.secondaryPhone = secondaryPhone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
