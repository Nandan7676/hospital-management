package com.meddibuddy.config;
import com.meddibuddy.user.*;import org.springframework.boot.CommandLineRunner;import org.springframework.context.annotation.Bean;import org.springframework.context.annotation.Configuration;import org.springframework.core.env.Environment;import org.springframework.security.crypto.password.PasswordEncoder;
@Configuration
public class DemoAdminSeed {
    @Bean
    CommandLineRunner seedAdmin(
            AppUserRepository users,
            PasswordEncoder encoder,
            Environment env) {
        return args -> {
            String email = env.getProperty("APP_ADMIN_EMAIL");
            String password = env.getProperty("APP_ADMIN_PASSWORD");
            if (email == null || email.isBlank() || password == null || password.isBlank()) {
                return;
            }
            if (password.length() < 12) {
                throw new IllegalStateException(
                        "APP_ADMIN_PASSWORD must contain at least 12 characters");
            }
            if (!users.existsByEmailIgnoreCase(email.trim())) {
                users.save(new AppUser(
                        "Administrator",
                        email.trim(),
                        encoder.encode(password),
                        Role.ADMIN));
            }
        };
    }
}
