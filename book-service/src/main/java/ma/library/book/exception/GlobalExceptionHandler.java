package ma.library.book.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BookNotFoundException.class)
    public ResponseEntity<Map<String, String>> notFound(BookNotFoundException ex) {
        return error(HttpStatus.NOT_FOUND, "BOOK_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(BookUnavailableException.class)
    public ResponseEntity<Map<String, String>> unavailable(BookUnavailableException ex) {
        return error(HttpStatus.CONFLICT, "BOOK_UNAVAILABLE", ex.getMessage());
    }

    @ExceptionHandler(DuplicateIsbnException.class)
    public ResponseEntity<Map<String, String>> duplicate(DuplicateIsbnException ex) {
        return error(HttpStatus.CONFLICT, "DUPLICATE_ISBN", ex.getMessage());
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<Map<String, String>> validation(WebExchangeBindException ex) {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("error", "VALIDATION_ERROR");
        ex.getFieldErrors().forEach(fe -> body.put(fe.getField(), fe.getDefaultMessage()));
        return ResponseEntity.badRequest().body(body);
    }

    private ResponseEntity<Map<String, String>> error(HttpStatus status, String code, String message) {
        return ResponseEntity.status(status).body(Map.of("error", code, "message", message));
    }
}
