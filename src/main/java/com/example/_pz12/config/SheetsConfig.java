package com.example._pz12.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Зчитує всі налаштування з application.yaml автоматично.
 *
 * Чому @ConfigurationProperties замість @Value?
 *  - @Value("${google.sheets.spreadsheet-id}") — хардкод назви property у коді
 *  - @ConfigurationProperties — всі налаштування згруповані в одному класі,
 *    легко тестувати, легко розширювати
 *
 * Префікс "google.sheets" відповідає структурі application.yaml:
 *   google:
 *     sheets:
 *       spreadsheet-id: ...
 *       range: ...
 */
@ConfigurationProperties(prefix = "google.sheets")
public record SheetsConfig(
        String spreadsheetId,
        String range,
        String credentialsPath
) {}
