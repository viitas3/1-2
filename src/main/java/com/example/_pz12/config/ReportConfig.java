package com.example._pz12.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Зчитує налаштування звіту з application.yaml:
 *   report:
 *     recipients: [...]
 *     subject: "..."
 */
@ConfigurationProperties(prefix = "report")
public record ReportConfig(
        List<String> recipients,
        String subject
) {}
