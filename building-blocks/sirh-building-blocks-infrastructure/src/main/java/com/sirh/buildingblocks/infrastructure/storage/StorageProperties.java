package com.sirh.buildingblocks.infrastructure.storage;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "sirh.storage")
public record StorageProperties(
        @NotBlank String provider,
        @NotBlank String localRootPath,
        @Min(1024) long maxFileSizeBytes,
        AzureProperties azure) {

    public StorageProperties {
        if (provider == null || provider.isBlank()) {
            provider = "local";
        }
        if (localRootPath == null || localRootPath.isBlank()) {
            localRootPath = "./storage";
        }
        if (maxFileSizeBytes <= 0) {
            maxFileSizeBytes = 20L * 1024L * 1024L;
        }
        if (azure == null) {
            azure = new AzureProperties(null, null, true);
        }
    }

    public record AzureProperties(String connectionString, String accountEndpoint, Boolean createContainersIfMissing) {

        public AzureProperties {
            if (createContainersIfMissing == null) {
                createContainersIfMissing = true;
            }
        }
    }
}
