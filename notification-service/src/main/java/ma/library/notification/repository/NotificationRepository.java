package ma.library.notification.repository;

import ma.library.notification.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByEventId(String eventId);
    List<Notification> findByUsernameOrderByCreatedAtDesc(String username);
}
