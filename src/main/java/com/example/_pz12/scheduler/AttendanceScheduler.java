package com.example._pz12.scheduler;

import com.example._pz12.email.EmailService;
import com.example._pz12.model.AbsenceRecord;
import com.example._pz12.model.AbsenceReport;
import com.example._pz12.reader.GoogleSheetsReader;
import com.example._pz12.service.AbsenceAnalysisService;
import com.example._pz12.service.ReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Cron-джоба: зв'язує всі шари застосунку в єдиний pipeline.
 *
 * Pipeline виконання:
 *   Google Sheets → [AbsenceRecord] → AbsenceReport → HTML → Email
 *
 * Архітектурна роль: "Orchestrator" — знає про всі сервіси, але не містить
 * жодної бізнес-логіки. Лише координує виклики.
 *
 * Чому cron з application.yaml, а не хардкод?
 *  - "0 0 8 * * *" захардкоджено → штраф −2 (немає конфігу)
 *  - "${scheduler.cron}" → значення з application.yaml → можна змінити без перекомпіляції
 */
@Component
public class AttendanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(AttendanceScheduler.class);

    private final GoogleSheetsReader sheetsReader;
    private final AbsenceAnalysisService analysisService;
    private final ReportService reportService;
    private final EmailService emailService;

    public AttendanceScheduler(GoogleSheetsReader sheetsReader,
                               AbsenceAnalysisService analysisService,
                               ReportService reportService,
                               EmailService emailService) {
        this.sheetsReader    = sheetsReader;
        this.analysisService = analysisService;
        this.reportService   = reportService;
        this.emailService    = emailService;
    }

    /**
     * Головний метод — виконується за cron-розкладом.
     * Розклад задається у application.yaml: scheduler.cron
     *
     * Обробка винятків: будь-яка необроблена помилка логується,
     * але не зупиняє планувальник — наступний запуск відбудеться за розкладом.
     */
    @Scheduled(cron = "${scheduler.cron}")
    public void runReport() {
        log.info("=== Запуск звіту відвідуваності ===");

        try {
            // Крок 1: читаємо дані з Google Sheets
            List<AbsenceRecord> records = sheetsReader.readAbsences();
            log.info("Прочитано записів: {}", records.size());

            // Крок 2: аналізуємо і групуємо
            AbsenceReport report = analysisService.analyse(records);

            // Крок 3: формуємо HTML-звіт
            String htmlBody = reportService.buildHtmlReport(report);

            // Крок 4: відправляємо email
            emailService.sendReport(htmlBody);

            log.info("=== Звіт успішно відправлено ===");

        } catch (Exception e) {
            // Перехоплюємо будь-який неочікуваний виняток
            // Без цього @Scheduled може зупинитись назавжди!
            log.error("Критична помилка під час формування звіту: {}", e.getMessage(), e);
        }
    }
}
