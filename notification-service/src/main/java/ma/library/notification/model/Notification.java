package ma.library.notification.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant de l'événement Kafka : garantit l'idempotence (pas de doublon si rejoué). */
    @Column(nullable = false, unique = true)
    private String eventId;

    @Column(nullable = false)
    private String username;

    private String email;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String subject;

    @Column(nullable = false, length = 2000)
    private String message;

    @Enumerated(EnumType.STRING)
    private NotificationStatus status;

    private Instant createdAt;

    protected Notification() {
    }

    public Notification(String eventId, String username, String email, String type, String subject, String message) {
        this.eventId = eventId;
        this.username = username;
        this.email = email;
        this.type = type;
        this.subject = subject;
        this.message = message;
        this.createdAt = Instant.now();
    }

    public void setStatus(NotificationStatus status) { this.status = status; }

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getType() { return type; }
    public String getSubject() { return subject; }
    public String getMessage() { return message; }
    public NotificationStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
