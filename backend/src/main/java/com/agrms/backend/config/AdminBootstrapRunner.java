package com.agrms.backend.config;

import com.agrms.backend.entity.UserEntity;
import com.agrms.backend.entity.enums.AccountStatus;
import com.agrms.backend.entity.enums.UserRole;
import com.agrms.backend.repository.UserRepository;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Optionally provisions an initial ADMIN account when BOOTSTRAP_ADMIN_EMAIL/PASSWORD
 * or ADMIN_EMAIL/ADMIN_PASSWORD are supplied via environment variables.
 */
@Component
public class AdminBootstrapRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String configuredEmail;
    private final String configuredPassword;

    public AdminBootstrapRunner(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            String bootstrapAdminEmail,
            String bootstrapAdminPassword) {
        this(userRepository, passwordEncoder, bootstrapAdminEmail, bootstrapAdminPassword, "", "");
    }

    @Autowired
    public AdminBootstrapRunner(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.admin-email:}") String bootstrapAdminEmail,
            @Value("${app.bootstrap.admin-password:}") String bootstrapAdminPassword,
            @Value("${app.bootstrap.fallback-admin-email:}") String fallbackAdminEmail,
            @Value("${app.bootstrap.fallback-admin-password:}") String fallbackAdminPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.configuredEmail = firstNonBlank(bootstrapAdminEmail, fallbackAdminEmail);
        this.configuredPassword = firstNonBlank(bootstrapAdminPassword, fallbackAdminPassword);
    }

    @Override
    public void run(String... args) {
        if (configuredEmail.isBlank()) {
            log.info("Admin bootstrap skipped: BOOTSTRAP_ADMIN_EMAIL / ADMIN_EMAIL is not configured.");
            return;
        }

        String normalizedEmail = configuredEmail.trim().toLowerCase();
        if (configuredPassword.isBlank()) {
            log.warn("Admin bootstrap skipped for '{}': BOOTSTRAP_ADMIN_PASSWORD / ADMIN_PASSWORD is not set.",
                    normalizedEmail);
            return;
        }

        Optional<UserEntity> existingOpt = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (existingOpt.isPresent()) {
            UserEntity existing = existingOpt.get();
            if (existing.getRole() == UserRole.ADMIN && existing.getStatus() == AccountStatus.ACTIVE) {
                log.info("Bootstrap ADMIN account already exists and is ACTIVE for '{}'.", normalizedEmail);
            } else {
                log.warn("Configured admin email '{}' already exists with role={} and status={}; preserving existing record.",
                        normalizedEmail, existing.getRole(), existing.getStatus());
            }
            return;
        }

        UserEntity admin = new UserEntity();
        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(passwordEncoder.encode(configuredPassword));
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(AccountStatus.ACTIVE);
        admin.setEmailVerified(true);
        userRepository.save(admin);

        log.info("Provisioned bootstrap ADMIN account for '{}'.", normalizedEmail);
    }

    private String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary;
        }
        return fallback != null ? fallback : "";
    }
}
