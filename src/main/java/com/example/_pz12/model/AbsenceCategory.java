package com.example._pz12.model;

import java.util.Optional;

/**
 * Категорії відсутності студента.
 * Кожна категорія знає, які позначки у клітинці їй відповідають.
 *
 * Навіщо enum, а не String?
 *  - Безпека типів: неможливо передати "якийсь рядок" туди, де очікується категорія
 *  - Легко додавати нові категорії без зміни логіки підрахунку
 *  - Зручно для switch/map
 */
public enum AbsenceCategory {

    SICK("Хворий"),
    HOSPITAL("Санчастина"),
    BUSINESS_TRIP("Відрядження"),
    VACATION("Відпустка");

    /** Людська назва для звіту */
    private final String displayName;

    AbsenceCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    /**
     * Парсить значення клітинки таблиці → категорію відсутності.
     *
     * Повертає Optional.empty() якщо клітинка порожня (студент присутній).
     * Повертає Optional.empty() якщо значення невідоме (захист від штрафу −2).
     *
     * @param cellValue значення клітинки з Google Sheets (може бути null!)
     * @return Optional з категорією, або empty якщо присутній / невідома позначка
     */
    public static Optional<AbsenceCategory> fromCellValue(String cellValue) {
        // Захист від null та порожнього рядка — студент присутній
        if (cellValue == null || cellValue.isBlank()) {
            return Optional.empty();
        }

        // Нормалізуємо: прибираємо пробіли по краях, приводимо до нижнього регістру
        String normalized = cellValue.strip().toLowerCase();

        return switch (normalized) {
            case "х", "хворий", "хвор"           -> Optional.of(SICK);
            case "сч", "санчастина", "санчасть"  -> Optional.of(HOSPITAL);
            case "вд", "відрядження", "відр"      -> Optional.of(BUSINESS_TRIP);
            case "вп", "відпустка", "відп"        -> Optional.of(VACATION);
            // Невідома позначка — логуємо і пропускаємо (не падаємо!)
            default -> Optional.empty();
        };
    }
}
