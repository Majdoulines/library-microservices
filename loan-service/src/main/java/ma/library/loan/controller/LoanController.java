package ma.library.loan.controller;

import jakarta.validation.Valid;
import ma.library.loan.dto.LoanRequest;
import ma.library.loan.exception.ForbiddenOperationException;
import ma.library.loan.model.Loan;
import ma.library.loan.service.LoanService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * L'identité de l'utilisateur est fournie par la gateway (en-têtes X-User-*),
 * après validation du JWT.
 */
@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService service;

    public LoanController(LoanService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Loan borrow(@Valid @RequestBody LoanRequest request,
                       @RequestHeader("X-User-Name") String username,
                       @RequestHeader(value = "X-User-Email", required = false) String email) {
        return service.borrow(request.bookId(), username, email);
    }

    @GetMapping("/me")
    public List<Loan> myLoans(@RequestHeader("X-User-Name") String username) {
        return service.findByUser(username);
    }

    /** Réservé aux administrateurs (règle appliquée dans la gateway). */
    @GetMapping
    public List<Loan> all() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Loan findById(@PathVariable Long id,
                         @RequestHeader("X-User-Name") String username,
                         @RequestHeader(value = "X-User-Roles", defaultValue = "") String roles) {
        return service.findById(id, username, isAdmin(roles));
    }

    @PutMapping("/{id}/return")
    public Loan returnLoan(@PathVariable Long id,
                           @RequestHeader("X-User-Name") String username,
                           @RequestHeader(value = "X-User-Roles", defaultValue = "") String roles) {
        return service.returnLoan(id, username, isAdmin(roles));
    }

    /** Déclenche manuellement la détection des retards (démo). */
    @PostMapping("/overdue-check")
    public String overdueCheck(@RequestHeader(value = "X-User-Roles", defaultValue = "") String roles) {
        if (!isAdmin(roles)) {
            throw new ForbiddenOperationException("Réservé aux administrateurs");
        }
        return service.notifyOverdueLoans() + " rappel(s) publié(s)";
    }

    private boolean isAdmin(String roles) {
        return roles.contains("ADMIN");
    }
}
