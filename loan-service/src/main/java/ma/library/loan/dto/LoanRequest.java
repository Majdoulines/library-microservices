package ma.library.loan.dto;

import jakarta.validation.constraints.NotNull;

public record LoanRequest(@NotNull Long bookId) {
}
