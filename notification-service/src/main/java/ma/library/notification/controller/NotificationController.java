package ma.library.notification.controller;

import ma.library.notification.model.Notification;
import ma.library.notification.service.NotificationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/me")
    public List<Notification> mine(@RequestHeader("X-User-Name") String username) {
        return service.findByUser(username);
    }

    /** Réservé aux administrateurs (règle appliquée dans la gateway). */
    @GetMapping
    public List<Notification> all() {
        return service.findAll();
    }
}
