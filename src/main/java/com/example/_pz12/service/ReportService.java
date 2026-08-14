package com.example._pz12.service;

import com.example._pz12.model.AbsenceCategory;
import com.example._pz12.model.AbsenceReport;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Формує HTML-звіт на основі AbsenceReport.
 *
 * Архітектурна роль: "Presenter" — знає лише як відобразити дані.
 * Не знає ні про Google Sheets, ні про email — лише форматування.
 *
 * Бонус +2: HTML-лист замість plain text (MimeMessageHelper).
 */
@Service
public class ReportService {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    /**
     * Генерує повний HTML-документ для email-звіту.
     *
     * @param report результат аналізу відвідуваності
     * @return рядок з HTML-кодом листа
     */
    public String buildHtmlReport(AbsenceReport report) {
        StringBuilder html = new StringBuilder();

        html.append(htmlHeader());
        html.append("<body>");
        html.append(titleSection());
        html.append(summarySection(report));
        html.append(detailsSection(report));
        html.append(footerSection());
        html.append("</body></html>");

        return html.toString();
    }

    // ── Секція 1: HTML заголовок зі стилями ──────────────────────────────────

    private String htmlHeader() {
        return """
                <!DOCTYPE html>
                <html lang="uk">
                <head>
                  <meta charset="UTF-8">
                  <style>
                    body { font-family: Arial, sans-serif; background: #f4f6f9;
                           margin: 0; padding: 20px; color: #333; }
                    .container { max-width: 700px; margin: 0 auto;
                                 background: #fff; border-radius: 8px;
                                 box-shadow: 0 2px 8px rgba(0,0,0,0.1); overflow: hidden; }
                    .header { background: #1a73e8; color: white;
                              padding: 24px 32px; }
                    .header h1 { margin: 0; font-size: 22px; }
                    .header p  { margin: 6px 0 0; opacity: 0.85; font-size: 14px; }
                    .section { padding: 24px 32px; border-bottom: 1px solid #eee; }
                    .section h2 { margin: 0 0 16px; font-size: 16px;
                                  color: #1a73e8; text-transform: uppercase;
                                  letter-spacing: 0.5px; }
                    .summary-grid { display: flex; gap: 12px; flex-wrap: wrap; }
                    .card { flex: 1; min-width: 120px; border-radius: 6px;
                            padding: 14px 16px; text-align: center; }
                    .card .count { font-size: 32px; font-weight: bold; }
                    .card .label { font-size: 12px; margin-top: 4px; opacity: 0.8; }
                    .sick      { background: #fce8e6; color: #c5221f; }
                    .hospital  { background: #e8f0fe; color: #1a73e8; }
                    .business  { background: #fef7e0; color: #b06000; }
                    .vacation  { background: #e6f4ea; color: #188038; }
                    .group-block { margin-bottom: 20px; }
                    .group-title { font-weight: bold; font-size: 15px;
                                   color: #444; margin-bottom: 8px;
                                   padding: 6px 10px; background: #f8f9fa;
                                   border-left: 4px solid #1a73e8;
                                   border-radius: 0 4px 4px 0; }
                    .category-row { margin: 6px 0 6px 16px; }
                    .badge { display: inline-block; padding: 2px 8px;
                             border-radius: 12px; font-size: 12px;
                             font-weight: bold; margin-right: 8px; }
                    .badge-sick     { background:#fce8e6; color:#c5221f; }
                    .badge-hospital { background:#e8f0fe; color:#1a73e8; }
                    .badge-business { background:#fef7e0; color:#b06000; }
                    .badge-vacation { background:#e6f4ea; color:#188038; }
                    .names { font-size: 14px; color: #555; }
                    .empty { color: #aaa; font-style: italic; font-size: 14px; }
                    .footer { padding: 16px 32px; text-align: center;
                              font-size: 12px; color: #aaa; }
                  </style>
                </head>
                """;
    }

    // ── Секція 2: Заголовок листа ─────────────────────────────────────────────

    private String titleSection() {
        String today = LocalDate.now().format(DATE_FORMATTER);
        return """
                <div class="container">
                  <div class="header">
                    <h1>📊 Звіт відвідуваності</h1>
                    <p>Сформовано: %s</p>
                  </div>
                """.formatted(today);
    }

    // ── Секція 3: Зведена таблиця по категоріях ───────────────────────────────

    private String summarySection(AbsenceReport report) {
        long sick     = report.countFor(AbsenceCategory.SICK);
        long hospital = report.countFor(AbsenceCategory.HOSPITAL);
        long business = report.countFor(AbsenceCategory.BUSINESS_TRIP);
        long vacation = report.countFor(AbsenceCategory.VACATION);
        long total    = sick + hospital + business + vacation;

        if (total == 0) {
            return """
                    <div class="section">
                      <h2>Зведена статистика</h2>
                      <p class="empty">✅ Всі студенти присутні</p>
                    </div>
                    """;
        }

        return """
                <div class="section">
                  <h2>Зведена статистика (всього відсутніх: %d)</h2>
                  <div class="summary-grid">
                    <div class="card sick">
                      <div class="count">%d</div>
                      <div class="label">🤒 Хворих</div>
                    </div>
                    <div class="card hospital">
                      <div class="count">%d</div>
                      <div class="label">🏥 Санчастина</div>
                    </div>
                    <div class="card business">
                      <div class="count">%d</div>
                      <div class="label">✈️ Відрядження</div>
                    </div>
                    <div class="card vacation">
                      <div class="count">%d</div>
                      <div class="label">🌴 Відпустка</div>
                    </div>
                  </div>
                </div>
                """.formatted(total, sick, hospital, business, vacation);
    }

    // ── Секція 4: Деталі по групах ────────────────────────────────────────────

    private String detailsSection(AbsenceReport report) {
        if (report.byGroupAndCategory().isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("""
                <div class="section">
                  <h2>Деталізація по групах</h2>
                """);

        for (Map.Entry<String, Map<AbsenceCategory, List<String>>> groupEntry
                : report.byGroupAndCategory().entrySet()) {

            String groupName = groupEntry.getKey();
            Map<AbsenceCategory, List<String>> byCategory = groupEntry.getValue();

            sb.append("""
                    <div class="group-block">
                      <div class="group-title">%s</div>
                    """.formatted(groupName));

            for (AbsenceCategory category : AbsenceCategory.values()) {
                List<String> students = byCategory.getOrDefault(category, List.of());
                if (!students.isEmpty()) {
                    sb.append("""
                              <div class="category-row">
                                <span class="badge %s">%s</span>
                                <span class="names">%s</span>
                              </div>
                            """.formatted(
                            badgeClass(category),
                            category.getDisplayName(),
                            String.join(", ", students)
                    ));
                }
            }

            sb.append("</div>"); // group-block
        }

        sb.append("</div>"); // section
        return sb.toString();
    }

    // ── Секція 5: Підвал листа ────────────────────────────────────────────────

    private String footerSection() {
        return """
                  <div class="footer">
                    Автоматичний звіт системи обліку відвідуваності · student-absence-tracker
                  </div>
                </div>
                """;
    }

    private String badgeClass(AbsenceCategory category) {
        return switch (category) {
            case SICK          -> "badge-sick";
            case HOSPITAL      -> "badge-hospital";
            case BUSINESS_TRIP -> "badge-business";
            case VACATION      -> "badge-vacation";
        };
    }
}
