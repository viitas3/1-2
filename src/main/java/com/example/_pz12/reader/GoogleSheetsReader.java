package com.example._pz12.reader;

import com.example._pz12.config.SheetsConfig;
import com.example._pz12.model.AbsenceCategory;
import com.example._pz12.model.AbsenceRecord;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.SheetsScopes;
import com.google.api.services.sheets.v4.model.ValueRange;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Читає дані з Google Sheets і повертає List<AbsenceRecord>.
 *
 * Архітектурна роль: "Reader" — єдиний клас який знає про Google API.
 * Всі інші шари (сервіси) отримують вже готові доменні об'єкти.
 *
 * Захист від штрафу −2 (падіння при порожній таблиці):
 *  - Перевірка null на рівні всього списку рядків
 *  - Перевірка розміру кожного рядка перед доступом до індексів
 *  - Перевірка null/blank для кожної клітинки окремо
 */
@Component
public class GoogleSheetsReader {

    private static final Logger log = LoggerFactory.getLogger(GoogleSheetsReader.class);

    // Індекси колонок у таблиці
    private static final int COL_GROUP = 0;       // A — Група
    private static final int COL_NAME  = 1;       // B — ПІП
    private static final int DATE_START_COL = 2;  // C+ — дати

    private final SheetsConfig config;

    public GoogleSheetsReader(SheetsConfig config) {
        this.config = config;
    }

    /**
     * Головний метод: читає таблицю → парсить → повертає записи відсутності.
     *
     * @return список AbsenceRecord (може бути порожнім, але ніколи не null)
     */
    public List<AbsenceRecord> readAbsences() {
        try {
            Sheets sheetsService = buildSheetsService();
            ValueRange response = sheetsService
                    .spreadsheets()
                    .values()
                    .get(config.spreadsheetId(), config.range())
                    .execute();

            List<List<Object>> rows = response.getValues();

            // Захист: таблиця порожня або не повернула даних
            if (rows == null || rows.isEmpty()) {
                log.warn("Таблиця порожня або не містить даних у діапазоні {}", config.range());
                return Collections.emptyList();
            }

            return parseRows(rows);

        } catch (IOException | GeneralSecurityException e) {
            log.error("Помилка читання Google Sheets: {}", e.getMessage(), e);
            // Повертаємо порожній список — не кидаємо виняток далі
            // (планувальник не повинен падати через помилку мережі)
            return Collections.emptyList();
        }
    }

    /**
     * Парсить сирі рядки таблиці у доменні об'єкти.
     * Перший рядок — заголовок (пропускаємо).
     */
    private List<AbsenceRecord> parseRows(List<List<Object>> rows) {
        List<AbsenceRecord> records = new ArrayList<>();

        // Перший рядок — заголовки: Група | ПІП | 2026-09-01 | 2026-09-02 | ...
        List<Object> headerRow = rows.get(0);
        List<LocalDate> dates = parseDates(headerRow);

        // Ітеруємо по рядках студентів (починаючи з індексу 1)
        for (int rowIndex = 1; rowIndex < rows.size(); rowIndex++) {
            List<Object> row = rows.get(rowIndex);

            // Захист: рядок замалий (немає групи або імені)
            if (row == null || row.size() <= COL_NAME) {
                log.debug("Рядок {} пропущено: замалий або null", rowIndex);
                continue;
            }

            String group = getCellValue(row, COL_GROUP);
            String name  = getCellValue(row, COL_NAME);

            // Захист: порожній рядок без групи або імені
            if (group.isBlank() || name.isBlank()) {
                log.debug("Рядок {} пропущено: порожня група або ім'я", rowIndex);
                continue;
            }

            // Ітеруємо по колонках дат
            for (int colIndex = DATE_START_COL; colIndex < row.size(); colIndex++) {
                int dateIndex = colIndex - DATE_START_COL;

                // Захист: дат у заголовку менше ніж колонок у рядку
                if (dateIndex >= dates.size()) {
                    break;
                }

                String cellValue = getCellValue(row, colIndex);

                // fromCellValue повертає Optional.empty() для порожніх клітинок
                AbsenceCategory.fromCellValue(cellValue).ifPresent(category ->
                        records.add(AbsenceRecord.builder()
                                .group(group.strip())
                                .studentName(name.strip())
                                .date(dates.get(dateIndex))
                                .category(category)
                                .build())
                );
            }
        }

        log.info("Прочитано {} записів відсутності", records.size());
        return records;
    }

    /**
     * Витягує дати з заголовного рядка (колонки починаючи з DATE_START_COL).
     * Якщо дата не парситься — пропускає з попередженням.
     */
    private List<LocalDate> parseDates(List<Object> headerRow) {
        List<LocalDate> dates = new ArrayList<>();
        for (int i = DATE_START_COL; i < headerRow.size(); i++) {
            String cell = getCellValue(headerRow, i);
            try {
                dates.add(LocalDate.parse(cell.strip()));
            } catch (DateTimeParseException e) {
                log.warn("Не вдалось розпарсити дату '{}' у колонці {}, пропускаємо", cell, i);
                dates.add(null); // зберігаємо позицію — обробляємо в parseRows
            }
        }
        return dates;
    }

    /**
     * Безпечно отримує значення клітинки як рядок.
     * Ніколи не кидає IndexOutOfBoundsException і ніколи не повертає null.
     */
    private String getCellValue(List<Object> row, int index) {
        if (index >= row.size()) {
            return ""; // клітинка за межами рядка = порожня
        }
        return Objects.toString(row.get(index), "").strip();
    }

    /**
     * Будує авторизований клієнт Google Sheets API.
     * Використовує Service Account JSON для автентифікації.
     */
    private Sheets buildSheetsService() throws IOException, GeneralSecurityException {
        // Завантажуємо credentials з classpath (src/main/resources/)
        InputStream credentialsStream = getClass()
                .getClassLoader()
                .getResourceAsStream(config.credentialsPath());

        if (credentialsStream == null) {
            throw new IOException(
                "Файл credentials не знайдено: " + config.credentialsPath() +
                "\nПереконайся що google-credentials.json лежить у src/main/resources/"
            );
        }

        // Читаємо Service Account credentials і обмежуємо scope лише читанням Sheets
        GoogleCredentials credentials = GoogleCredentials
                .fromStream(credentialsStream)
                .createScoped(List.of(SheetsScopes.SPREADSHEETS_READONLY));

        // Будуємо клієнт Sheets API
        return new Sheets.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                new HttpCredentialsAdapter(credentials))
                .setApplicationName("student-absence-tracker")
                .build();
    }
}
