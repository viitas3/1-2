package com.example._pz12.email;

import com.example._pz12.config.ReportConfig;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Відправляє HTML email-звіт через SMTP (Spring Mail).
 *
 * Бонус +2: MimeMessageHelper з html=true → HTML-лист замість plain text.
 * Бонус +1: кілька отримувачів (куратори груп) з application.yaml.
 *
 * Чому окремий клас, а не в Scheduler?
 *  - Single Responsibility: Scheduler знає "коли", EmailService знає "як відправити"
 *  - Легко замінити реалізацію (напр. на SendGrid) без зміни Scheduler
 *  - Легко мокати у тестах
 */
@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final ReportConfig reportConfig;

    public EmailService(JavaMailSender mailSender, ReportConfig reportConfig) {
        this.mailSender = mailSender;
        this.reportConfig = reportConfig;
    }

    /**
     * Відправляє HTML-звіт усім отримувачам із конфігурації.
     *
     * @param htmlBody HTML-вміст листа (від ReportService)
     */
    public void sendReport(String htmlBody) {
        List<String> recipients = reportConfig.recipients();

        if (recipients == null || recipients.isEmpty()) {
            log.warn("Список отримувачів порожній — email не відправлено. " +
                     "Перевір report.recipients у application.yaml");
            return;
        }

        // Відправляємо кожному отримувачу окремо
        // (можна зробити BCC, але окремі листи — більш коректно для кураторів)
        for (String recipient : recipients) {
            sendToRecipient(recipient, htmlBody);
        }
    }

    private void sendToRecipient(String recipient, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();

            // MimeMessageHelper з multipart=true та UTF-8
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(recipient);
            helper.setSubject(reportConfig.subject());
            helper.setText(htmlBody, true);  // true = HTML (бонус +2!)

            mailSender.send(message);
            log.info("Email успішно відправлено на {}", recipient);

        } catch (MessagingException e) {
            log.error("Помилка формування листа для {}: {}", recipient, e.getMessage(), e);
        } catch (MailException e) {
            log.error("Помилка відправки SMTP для {}: {}", recipient, e.getMessage(), e);
        }
    }
}
