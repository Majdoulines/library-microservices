package ma.library.notification.service;

import ma.library.notification.event.LoanEvent;
import ma.library.notification.event.LoanEventType;
import ma.library.notification.model.Notification;
import ma.library.notification.model.NotificationStatus;
import ma.library.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class NotificationServiceTest {

    private final NotificationRepository repository = mock(NotificationRepository.class);
    private final EmailSender emailSender = mock(EmailSender.class);
    private final NotificationService service = new NotificationService(repository, emailSender);

    private final LoanEvent event = new LoanEvent("evt-1", LoanEventType.LOAN_CREATED, 10L, 1L, "Clean Code",
            "user", "user@library.ma", "2026-12-07", "2026-12-21", "2026-12-07T10:00:00Z");

    @Test
    void handle_createsAndSendsNotification() {
        when(emailSender.send(anyString(), anyString(), anyString())).thenReturn(NotificationStatus.SENT);

        service.handle(event);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getSubject()).contains("Clean Code");
        assertThat(captor.getValue().getMessage()).contains("2026-12-21");
        assertThat(captor.getValue().getStatus()).isEqualTo(NotificationStatus.SENT);
    }

    @Test
    void handle_isIdempotent() {
        when(repository.existsByEventId("evt-1")).thenReturn(true);

        service.handle(event);

        verify(repository, never()).save(any());
        verifyNoInteractions(emailSender);
    }
}
