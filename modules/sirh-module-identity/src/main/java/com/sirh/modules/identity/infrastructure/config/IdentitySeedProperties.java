package com.sirh.modules.identity.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sirh.identity")
public record IdentitySeedProperties(boolean seedDemoData, String demoPassword) {

    public IdentitySeedProperties {
        if (demoPassword == null || demoPassword.isBlank()) {
            demoPassword = "SirhDemo123!";
        }
    }
}
