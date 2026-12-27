package com.educore.educore_api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.educore.educore_api.entity.User;
import com.educore.educore_api.enums.PlatformRole;
import com.educore.educore_api.repository.UserRepository;

@Configuration
@Profile("!test")
@ConditionalOnProperty(
    name = "educore.bootstrap.platform-admin.enabled",
    havingValue = "true"
)
public class PlatformAdminBootstrap {

    @Bean
    ApplicationRunner createInitialPlatformAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${EDUCORE_PLATFORM_ADMIN_FULL_NAME:}") String fullName,
            @Value("${EDUCORE_PLATFORM_ADMIN_EMAIL:}") String email,
            @Value("${EDUCORE_PLATFORM_ADMIN_PASSWORD:}") String password) {

        return args -> {

            if (userRepository.existsByPlatformRole(
                    PlatformRole.PLATFORM_ADMIN)) {
                return;
            }

            if (fullName.isBlank() || email.isBlank()
                    || password.length() < 12) {
                throw new IllegalStateException(
                    "Initial platform admin details are missing or invalid."
                );
            }

            if (userRepository.existsByEmailIgnoreCase(email.trim())) {
                throw new IllegalStateException(
                    "The configured platform admin email already belongs to another account."
                );
            }

            User admin = new User(
                fullName.trim(),
                email.trim().toLowerCase(java.util.Locale.ROOT),
                passwordEncoder.encode(password),
                PlatformRole.PLATFORM_ADMIN
            );

            userRepository.save(admin);
        };
    }
}