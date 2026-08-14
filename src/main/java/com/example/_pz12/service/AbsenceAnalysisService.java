package com.example._pz12.service;

import com.example._pz12.model.AbsenceCategory;
import com.example._pz12.model.AbsenceRecord;
import com.example._pz12.model.AbsenceReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Аналізує список записів відсутності і формує структуровані дані для звіту.
 *
 * Архітектурна роль: "Service" — чиста бізнес-логіка без залежностей на зовнішні API.
 * Легко тестувати: отримує List<AbsenceRecord>, повертає AbsenceReport.
 * Не знає ні про Google Sheets, ні про email.
 */
@Service
public class AbsenceAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(AbsenceAnalysisService.class);
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /**
     * Головний метод: аналізує записи і будує звіт.
     *
     * @param records список записів відсутності (може бути порожнім)
     * @return AbsenceReport із підрахунками і групуванням
     */
    public AbsenceReport analyse(List<AbsenceRecord> records) {
        if (records == null || records.isEmpty()) {
            log.info("Список записів порожній — повертаємо порожній звіт");
            return emptyReport();
        }

        log.info("Аналізуємо {} записів відсутності", records.size());

        // 1. Підрахунок по категоріях (загальний по всіх групах)
        Map<AbsenceCategory, Long> totalByCategory = records.stream()
                .collect(Collectors.groupingBy(
                        AbsenceRecord::category,
                        Collectors.counting()
                ));

        // 2. Групування: Група → Категорія → Список імен
        //    TreeMap — щоб групи у звіті йшли в алфавітному порядку
        Map<String, Map<AbsenceCategory, List<String>>> byGroupAndCategory = records.stream()
                .collect(Collectors.groupingBy(
                        AbsenceRecord::group,
                        TreeMap::new,                          // сортуємо групи за назвою
                        Collectors.groupingBy(
                                AbsenceRecord::category,
                                Collectors.mapping(
                                        record -> {
                                            String dateStr = record.date() != null ? record.date().format(DATE_FORMATTER) : "Невідома дата";
                                            return String.format("%s (%s)", record.studentName(), dateStr);
                                        },
                                        Collectors.toList()    // список імен з датою
                                )
                        )
                ));

        logSummary(totalByCategory);
        return new AbsenceReport(totalByCategory, byGroupAndCategory);
    }

    /**
     * Повертає порожній звіт коли немає даних.
     * Захист від NullPointerException у шарі звіту.
     */
    private AbsenceReport emptyReport() {
        return new AbsenceReport(Map.of(), Map.of());
    }

    private void logSummary(Map<AbsenceCategory, Long> total) {
        log.info("Підсумок: хворих={}, санчастина={}, відрядження={}, відпустка={}",
                total.getOrDefault(AbsenceCategory.SICK, 0L),
                total.getOrDefault(AbsenceCategory.HOSPITAL, 0L),
                total.getOrDefault(AbsenceCategory.BUSINESS_TRIP, 0L),
                total.getOrDefault(AbsenceCategory.VACATION, 0L));
    }
}
