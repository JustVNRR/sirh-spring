package com.sirh.modules.humanresources.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sirh.hr")
public record HumanResourcesSeedProperties(boolean seedDemoData) {}
