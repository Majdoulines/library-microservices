package ma.library.auth.config;

import ma.library.auth.model.AppUser;
import ma.library.auth.model.Role;
import ma.library.auth.repository.AppUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Comptes de démonstration : admin/admin123 et user/user123. */
@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seedUsers(AppUserRepository repository, PasswordEncoder encoder) {
        return args -> {
            if (!repository.existsByUsername("admin")) {
                repository.save(new AppUser("admin", encoder.encode("admin123"), "admin@library.ma", Role.ADMIN));
            }
            if (!repository.existsByUsername("user")) {
                repository.save(new AppUser("user", encoder.encode("user123"), "user@library.ma", Role.USER));
            }
        };
    }
}
