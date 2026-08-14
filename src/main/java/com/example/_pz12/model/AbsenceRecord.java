package com.example._pz12.model;

import lombok.Builder;

import java.time.LocalDate;

/**
 * Незмінний запис факту відсутності одного студента в конкретну дату.
 *
 * Чому Java record, а не @Value (Lombok)?
 *  - Java record (Java 16+) — вбудований у мову immutable data carrier
 *  - Генерує аксесори БЕЗ префіксу "get": group(), studentName(), date(), category()
 *  - Це дозволяє використовувати method references у Stream API:
 *      records.stream().collect(groupingBy(AbsenceRecord::group))  ← працює!
 *  - @Builder від Lombok додаємо для зручного створення об'єктів
 *
 * Приклад рядка таблиці:
 *  | КН-11 | Іваненко Іван | 2026-09-01 | х |
 *   ↓
 *  AbsenceRecord(group="КН-11", studentName="Іваненко Іван",
 *                date=2026-09-01, category=SICK)
 */
@Builder
public record AbsenceRecord(

        /** Назва групи студентів (напр. "КН-11") */
        String group,

        /** Прізвище та ім'я студента (напр. "Іваненко Іван") */
        String studentName,

        /** Дата відсутності */
        LocalDate date,

        /** Категорія відсутності */
        AbsenceCategory category

) {}

