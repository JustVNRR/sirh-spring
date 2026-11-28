package com.sirh.modules.organization.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sirh.organization")
public record OrganizationSeedProperties(boolean seedDemoData) {}
