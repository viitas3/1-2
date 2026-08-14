package com.example._pz12.model;

import java.util.List;
import java.util.Map;

/**
 * Результат аналізу відвідуваності — готові дані для формування звіту.
 *
 * Чому record, а не клас?
 *  - Java record = immutable data carrier: ідеально для передачі між шарами
 *  - Автоматично генерує: конструктор, геттери, equals, hashCode, toString
 *  - Читається як "контракт даних": одразу видно що містить
 *
 * Структура:
 *  totalByCategory:  { SICK → 3, HOSPITAL → 1, BUSINESS_TRIP → 2, VACATION → 1 }
 *  byGroupAndCategory: {
 *    "КН-11" → { SICK → ["Іваненко Іван", "Сидоренко Олег"], BUSINESS_TRIP → ["Іваненко Іван"] },
 *    "КН-22" → { SICK → ["Коваленко Аліна"], ... }
 *  }
 */
public record AbsenceReport(

        /**
         * Загальна кількість відсутніх по кожній категорії (по всіх групах).
         * Ключ — категорія, значення — кількість записів.
         */
        Map<AbsenceCategory, Long> totalByCategory,

        /**
         * Деталізація по групах і категоріях.
         * Зовнішній ключ — назва групи ("КН-11").
         * Внутрішній ключ — категорія відсутності.
         * Значення — список імен студентів (може повторюватись, якщо були відсутні кілька разів).
         */
        Map<String, Map<AbsenceCategory, List<String>>> byGroupAndCategory

) {
        /**
         * Зручний метод: загальна кількість по конкретній категорії.
         * Повертає 0 якщо категорія відсутня в map.
         */
        public long countFor(AbsenceCategory category) {
                return totalByCategory.getOrDefault(category, 0L);
        }

        /**
         * Зручний метод: список студентів групи по категорії.
         * Повертає порожній список якщо немає таких записів.
         */
        public List<String> studentsFor(String group, AbsenceCategory category) {
                return byGroupAndCategory
                        .getOrDefault(group, Map.of())
                        .getOrDefault(category, List.of());
        }
}
