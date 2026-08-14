package com.example._pz12.service;

import com.example._pz12.model.AbsenceCategory;
import com.example._pz12.model.AbsenceRecord;
import com.example._pz12.model.AbsenceReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit-тести для AbsenceAnalysisService.
 *
 * Чому це важливо?
 *  - ТЗ явно вимагає "тести підрахунку" — без них максимум 17/20
 *  - Тестуємо чисту логіку без Spring-контексту → швидко (< 100ms)
 *  - Фіксовані вхідні дані → детерміновані результати
 */
@DisplayName("AbsenceAnalysisService: підрахунок і групування")
class AbsenceAnalysisServiceTest {

    private AbsenceAnalysisService service;

    // Фіксована дата для тестів
    private static final LocalDate DATE1 = LocalDate.of(2026, 9, 1);
    private static final LocalDate DATE2 = LocalDate.of(2026, 9, 2);

    @BeforeEach
    void setUp() {
        // Без Spring — просто new (ніяких залежностей!)
        service = new AbsenceAnalysisService();
    }

    // ── Тести на порожній вхід ────────────────────────────────────────────────

    @Test
    @DisplayName("Порожній список → порожній звіт (не кидає виняток)")
    void shouldHandleEmptyList() {
        AbsenceReport report = service.analyse(List.of());

        assertThat(report.totalByCategory()).isEmpty();
        assertThat(report.byGroupAndCategory()).isEmpty();
    }

    @Test
    @DisplayName("Null список → порожній звіт (не кидає NullPointerException)")
    void shouldHandleNullList() {
        AbsenceReport report = service.analyse(null);

        assertThat(report.totalByCategory()).isEmpty();
        assertThat(report.byGroupAndCategory()).isEmpty();
    }

    // ── Тести підрахунку по категоріях ───────────────────────────────────────

    @Test
    @DisplayName("Рахує кількість хворих по всіх групах")
    void shouldCountSickCorrectly() {
        List<AbsenceRecord> records = List.of(
                record("КН-11", "Іваненко Іван",  DATE1, AbsenceCategory.SICK),
                record("КН-11", "Сидоренко Олег", DATE1, AbsenceCategory.SICK),
                record("КН-22", "Мельник Дмитро", DATE2, AbsenceCategory.BUSINESS_TRIP)
        );

        AbsenceReport report = service.analyse(records);

        assertThat(report.countFor(AbsenceCategory.SICK)).isEqualTo(2);
        assertThat(report.countFor(AbsenceCategory.BUSINESS_TRIP)).isEqualTo(1);
        assertThat(report.countFor(AbsenceCategory.HOSPITAL)).isEqualTo(0);
        assertThat(report.countFor(AbsenceCategory.VACATION)).isEqualTo(0);
    }

    @Test
    @DisplayName("Рахує всі чотири категорії одночасно")
    void shouldCountAllCategoriesCorrectly() {
        List<AbsenceRecord> records = List.of(
                record("КН-11", "Студент А", DATE1, AbsenceCategory.SICK),
                record("КН-11", "Студент Б", DATE1, AbsenceCategory.HOSPITAL),
                record("КН-22", "Студент В", DATE2, AbsenceCategory.BUSINESS_TRIP),
                record("КН-22", "Студент Г", DATE2, AbsenceCategory.VACATION),
                record("КН-22", "Студент Д", DATE2, AbsenceCategory.SICK)
        );

        AbsenceReport report = service.analyse(records);

        assertThat(report.countFor(AbsenceCategory.SICK)).isEqualTo(2);
        assertThat(report.countFor(AbsenceCategory.HOSPITAL)).isEqualTo(1);
        assertThat(report.countFor(AbsenceCategory.BUSINESS_TRIP)).isEqualTo(1);
        assertThat(report.countFor(AbsenceCategory.VACATION)).isEqualTo(1);
    }

    // ── Тести групування по групах ────────────────────────────────────────────

    @Test
    @DisplayName("Групує студентів по назві групи")
    void shouldGroupByGroupName() {
        List<AbsenceRecord> records = List.of(
                record("КН-11", "Іваненко Іван",   DATE1, AbsenceCategory.SICK),
                record("КН-22", "Мельник Дмитро",  DATE1, AbsenceCategory.SICK),
                record("КН-22", "Коваленко Аліна", DATE2, AbsenceCategory.VACATION)
        );

        AbsenceReport report = service.analyse(records);

        assertThat(report.byGroupAndCategory()).containsKeys("КН-11", "КН-22");
    }

    @Test
    @DisplayName("Список студентів по групі та категорії правильний")
    void shouldListStudentsByGroupAndCategory() {
        List<AbsenceRecord> records = List.of(
                record("КН-11", "Іваненко Іван",   DATE1, AbsenceCategory.SICK),
                record("КН-11", "Сидоренко Олег",  DATE2, AbsenceCategory.SICK),
                record("КН-11", "Петренко Марія",  DATE1, AbsenceCategory.HOSPITAL)
        );

        AbsenceReport report = service.analyse(records);

        List<String> sickInKN11 = report.studentsFor("КН-11", AbsenceCategory.SICK);
        assertThat(sickInKN11)
                .hasSize(2)
                .contains("Іваненко Іван (01.09.2026)", "Сидоренко Олег (02.09.2026)");

        List<String> hospitalInKN11 = report.studentsFor("КН-11", AbsenceCategory.HOSPITAL);
        assertThat(hospitalInKN11)
                .hasSize(1)
                .containsExactly("Петренко Марія (01.09.2026)");
    }

    @Test
    @DisplayName("studentsFor повертає порожній список для відсутньої групи/категорії")
    void shouldReturnEmptyListForMissingGroupOrCategory() {
        AbsenceReport report = service.analyse(List.of(
                record("КН-11", "Іваненко Іван", DATE1, AbsenceCategory.SICK)
        ));

        // Група існує, але категорії немає
        assertThat(report.studentsFor("КН-11", AbsenceCategory.VACATION)).isEmpty();
        // Групи взагалі немає
        assertThat(report.studentsFor("КН-99", AbsenceCategory.SICK)).isEmpty();
    }

    @Test
    @DisplayName("Групи у звіті відсортовані за алфавітом")
    void shouldSortGroupsAlphabetically() {
        List<AbsenceRecord> records = List.of(
                record("КН-33", "Студент А", DATE1, AbsenceCategory.SICK),
                record("КН-11", "Студент Б", DATE1, AbsenceCategory.SICK),
                record("КН-22", "Студент В", DATE1, AbsenceCategory.SICK)
        );

        AbsenceReport report = service.analyse(records);

        assertThat(report.byGroupAndCategory().keySet())
                .containsExactly("КН-11", "КН-22", "КН-33");
    }

    // ── Допоміжний метод для створення тестових даних ────────────────────────

    private AbsenceRecord record(String group, String name,
                                  LocalDate date, AbsenceCategory category) {
        return AbsenceRecord.builder()
                .group(group)
                .studentName(name)
                .date(date)
                .category(category)
                .build();
    }
}
