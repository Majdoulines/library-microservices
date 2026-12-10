package ma.library.loan.service;

import ma.library.loan.client.BookClient;
import ma.library.loan.dto.BookDto;
import ma.library.loan.event.LoanEvent;
import ma.library.loan.event.LoanEventType;
import ma.library.loan.exception.BookUnavailableException;
import ma.library.loan.exception.LoanRuleException;
import ma.library.loan.model.Loan;
import ma.library.loan.model.LoanStatus;
import ma.library.loan.repository.LoanRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LoanServiceTest {

    private LoanRepository repository;
    private BookClient bookClient;
    private ApplicationEventPublisher events;
    private LoanService service;

    @BeforeEach
    void setUp() {
        repository = mock(LoanRepository.class);
        bookClient = mock(BookClient.class);
        events = mock(ApplicationEventPublisher.class);
        Clock clock = Clock.fixed(Instant.parse("2026-12-07T10:00:00Z"), ZoneOffset.UTC);
        service = new LoanService(repository, bookClient, events, clock, 3, 14);
    }

    @Test
    void borrow_reservesBookSavesLoanAndPublishesEvent() {
        when(bookClient.reserve(1L)).thenReturn(new BookDto(1L, "Clean Code", "R. Martin", "111", "Info", 3, 2));
        when(repository.saveAndFlush(any(Loan.class))).thenAnswer(inv -> inv.getArgument(0));

        Loan loan = service.borrow(1L, "user", "user@library.ma");

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.BORROWED);
        assertThat(loan.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 21));
        ArgumentCaptor<LoanEvent> captor = ArgumentCaptor.forClass(LoanEvent.class);
        verify(events).publishEvent(captor.capture());
        assertThat(captor.getValue().type()).isEqualTo(LoanEventType.LOAN_CREATED);
    }

    @Test
    void borrow_isRefusedWhenLimitReached() {
        when(repository.countByUsernameAndStatus("user", LoanStatus.BORROWED)).thenReturn(3L);

        assertThatThrownBy(() -> service.borrow(1L, "user", "u@x.ma")).isInstanceOf(LoanRuleException.class);
        verifyNoInteractions(bookClient);
    }

    @Test
    void borrow_propagatesUnavailability() {
        when(bookClient.reserve(2L)).thenThrow(new BookUnavailableException(2L));

        assertThatThrownBy(() -> service.borrow(2L, "user", "u@x.ma")).isInstanceOf(BookUnavailableException.class);
        verify(repository, never()).saveAndFlush(any());
        verifyNoInteractions(events);
    }

    @Test
    void returnLoan_marksReturnedAndPublishesEvent() {
        Loan loan = new Loan(1L, "Clean Code", "user", "u@x.ma", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15));
        when(repository.findById(10L)).thenReturn(Optional.of(loan));

        service.returnLoan(10L, "user", false);

        assertThat(loan.getStatus()).isEqualTo(LoanStatus.RETURNED);
        assertThat(loan.getReturnDate()).isEqualTo(LocalDate.of(2026, 12, 7));
        verify(events).publishEvent(any(LoanEvent.class));
    }
}
