package com.example._pz12.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Тести для AbsenceCategory.fromCellValue()
 *
 * Навіщо тестувати саме це?
 *  - Це єдина "логіка розпізнавання" — якщо вона хибить, весь звіт буде неправильним
 *  - ТЗ вимагає підтримку різних форматів: "х", "хворий", "сч", тощо
 *  - Захист від штрафу −2: порожні/null клітинки НЕ повинні спричиняти помилку
 */
@DisplayName("AbsenceCategory: парсинг значень клітинки")
class AbsenceCategoryTest {

    // ── Тести на розпізнавання кожної категорії ─────────────────────────────

    @ParameterizedTest(name = "''{0}'' → SICK")
    @ValueSource(strings = {"х", "Х", "хворий", "Хворий", "ХВОРИЙ", "хвор", " х "})
    @DisplayName("Розпізнає категорію SICK (хворий)")
    void shouldRecognizeSick(String cellValue) {
        Optional<AbsenceCategory> result = AbsenceCategory.fromCellValue(cellValue);
        assertThat(result).isPresent().contains(AbsenceCategory.SICK);
    }

    @ParameterizedTest(name = "''{0}'' → HOSPITAL")
    @ValueSource(strings = {"сч", "СЧ", "санчастина", "Санчастина", "санчасть"})
    @DisplayName("Розпізнає категорію HOSPITAL (санчастина)")
    void shouldRecognizeHospital(String cellValue) {
        Optional<AbsenceCategory> result = AbsenceCategory.fromCellValue(cellValue);
        assertThat(result).isPresent().contains(AbsenceCategory.HOSPITAL);
    }

    @ParameterizedTest(name = "''{0}'' → BUSINESS_TRIP")
    @ValueSource(strings = {"вд", "ВД", "відрядження", "Відрядження", "відр"})
    @DisplayName("Розпізнає категорію BUSINESS_TRIP (відрядження)")
    void shouldRecognizeBusinessTrip(String cellValue) {
        Optional<AbsenceCategory> result = AbsenceCategory.fromCellValue(cellValue);
        assertThat(result).isPresent().contains(AbsenceCategory.BUSINESS_TRIP);
    }

    @ParameterizedTest(name = "''{0}'' → VACATION")
    @ValueSource(strings = {"вп", "ВП", "відпустка", "Відпустка", "відп"})
    @DisplayName("Розпізнає категорію VACATION (відпустка)")
    void shouldRecognizeVacation(String cellValue) {
        Optional<AbsenceCategory> result = AbsenceCategory.fromCellValue(cellValue);
        assertThat(result).isPresent().contains(AbsenceCategory.VACATION);
    }

    // ── Тести на "присутній" (порожня клітинка) ──────────────────────────────

    @ParameterizedTest(name = "''{0}'' → empty (присутній)")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t"})
    @DisplayName("Повертає empty для null/порожнього рядка (студент присутній)")
    void shouldReturnEmptyForBlankOrNull(String cellValue) {
        Optional<AbsenceCategory> result = AbsenceCategory.fromCellValue(cellValue);
        assertThat(result).isEmpty();
    }

    // ── Тест на невідому позначку (не падає!) ────────────────────────────────

    @ParameterizedTest(name = "''{0}'' → empty (невідома позначка)")
    @ValueSource(strings = {"???", "absent", "немає", "1", "-"})
    @DisplayName("Повертає empty для невідомої позначки (не кидає виняток!)")
    void shouldReturnEmptyForUnknownValue(String cellValue) {
        Optional<AbsenceCategory> result = AbsenceCategory.fromCellValue(cellValue);
        assertThat(result).isEmpty();
    }

    // ── Тест displayName ─────────────────────────────────────────────────────

    @Test
    @DisplayName("Кожна категорія має displayName для звіту")
    void shouldHaveDisplayNames() {
        assertThat(AbsenceCategory.SICK.getDisplayName()).isEqualTo("Хворий");
        assertThat(AbsenceCategory.HOSPITAL.getDisplayName()).isEqualTo("Санчастина");
        assertThat(AbsenceCategory.BUSINESS_TRIP.getDisplayName()).isEqualTo("Відрядження");
        assertThat(AbsenceCategory.VACATION.getDisplayName()).isEqualTo("Відпустка");
    }
}
