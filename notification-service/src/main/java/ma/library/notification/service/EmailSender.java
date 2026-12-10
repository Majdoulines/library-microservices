package ma.library.notification.service;

import ma.library.notification.model.NotificationStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Envoie l'e-mail (Mailpit en local) ; si l'envoi est désactivé ou échoue, la notification reste tracée. */
@Component
public class EmailSender {

    private static final Logger log = LoggerFactory.getLogger(EmailSender.class);

    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String from;

    public EmailSender(JavaMailSender mailSender,
                       @Value("${app.mail.enabled:false}") boolean enabled,
                       @Value("${app.mail.from:bibliotheque@library.ma}") String from) {
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.from = from;
    }

    public NotificationStatus send(String to, String subject, String body) {
        log.info("[NOTIFICATION] À: {} | {} | {}", to, subject, body);
        if (!enabled || to == null || to.isBlank()) {
            return NotificationStatus.LOGGED_ONLY;
        }
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setFrom(from);
            mail.setTo(to);
            mail.setSubject(subject);
            mail.setText(body);
            mailSender.send(mail);
            return NotificationStatus.SENT;
        } catch (Exception ex) {
            log.warn("Envoi de l'e-mail impossible : {}", ex.getMessage());
            return NotificationStatus.FAILED;
        }
    }
}
