package ma.library.notification.service;

import ma.library.notification.event.LoanEvent;
import ma.library.notification.model.Notification;
import ma.library.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;
    private final EmailSender emailSender;

    public NotificationService(NotificationRepository repository, EmailSender emailSender) {
        this.repository = repository;
        this.emailSender = emailSender;
    }

    @Transactional
    public void handle(LoanEvent event) {
        if (repository.existsByEventId(event.eventId())) {
            log.info("Événement {} déjà traité, ignoré", event.eventId());
            return;
        }
        String subject = subjectFor(event);
        String body = bodyFor(event);
        Notification notification = new Notification(event.eventId(), event.username(), event.userEmail(),
                event.type().name(), subject, body);
        notification.setStatus(emailSender.send(event.userEmail(), subject, body));
        repository.save(notification);
    }

    public List<Notification> findByUser(String username) {
        return repository.findByUsernameOrderByCreatedAtDesc(username);
    }

    public List<Notification> findAll() {
        return repository.findAll();
    }

    static String subjectFor(LoanEvent e) {
        return switch (e.type()) {
            case LOAN_CREATED -> "Confirmation d'emprunt : " + e.bookTitle();
            case LOAN_RETURNED -> "Retour enregistré : " + e.bookTitle();
            case LOAN_OVERDUE -> "Rappel : retour en retard pour " + e.bookTitle();
        };
    }

    static String bodyFor(LoanEvent e) {
        return switch (e.type()) {
            case LOAN_CREATED -> "Bonjour " + e.username() + ",\n\nVous avez emprunté « " + e.bookTitle()
                    + " » le " + e.loanDate() + ". Merci de le rendre avant le " + e.dueDate() + ".\n\nLa Bibliothèque";
            case LOAN_RETURNED -> "Bonjour " + e.username() + ",\n\nNous confirmons le retour de « " + e.bookTitle()
                    + " ». Merci et à bientôt !\n\nLa Bibliothèque";
            case LOAN_OVERDUE -> "Bonjour " + e.username() + ",\n\nLe livre « " + e.bookTitle()
                    + " » devait être rendu le " + e.dueDate() + ". Merci de le rapporter dès que possible.\n\nLa Bibliothèque";
        };
    }
}
