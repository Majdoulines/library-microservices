package ma.library.auth.service;

import ma.library.auth.dto.LoginRequest;
import ma.library.auth.dto.RegisterRequest;
import ma.library.auth.dto.TokenResponse;
import ma.library.auth.model.AppUser;
import ma.library.auth.model.Role;
import ma.library.auth.repository.AppUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(AppUserRepository repository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    public TokenResponse register(RegisterRequest request) {
        if (repository.existsByUsername(request.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce nom d'utilisateur existe déjà");
        }
        AppUser user = repository.save(new AppUser(request.username(),
                passwordEncoder.encode(request.password()), request.email(), Role.USER));
        return toToken(user);
    }

    public TokenResponse login(LoginRequest request) {
        // Lève BadCredentialsException (-> 401) si les identifiants sont faux
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        AppUser user = repository.findByUsername(request.username()).orElseThrow();
        return toToken(user);
    }

    private TokenResponse toToken(AppUser user) {
        return new TokenResponse(jwtService.generateToken(user), "Bearer",
                jwtService.getExpirationSeconds(), user.getUsername(), user.getRole().name());
    }
}
