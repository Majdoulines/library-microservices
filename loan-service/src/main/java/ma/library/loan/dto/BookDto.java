package ma.library.loan.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Vue d'un livre telle que renvoyée par book-service (cf. contrats). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BookDto(Long id, String title, String author, String isbn, String category,
                      Integer totalCopies, Integer availableCopies) {
}
