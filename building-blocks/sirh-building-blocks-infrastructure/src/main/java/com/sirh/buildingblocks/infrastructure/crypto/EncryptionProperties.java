package com.sirh.buildingblocks.infrastructure.crypto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "sirh.encryption")
public record EncryptionProperties(
        @NotBlank(message = "sirh.encryption.master-key must be configured")
                @Size(min = 32, message = "sirh.encryption.master-key must be at least 32 characters")
                String masterKey) {}
