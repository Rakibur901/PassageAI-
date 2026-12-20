package com.PassageAI.backend.config;

import com.PassageAI.backend.entity.Role;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.repository.UserRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the first ADMIN user from environment variables on startup. Roles are
 * never chosen at registration, so this is the supported way to bootstrap an
 * admin without committing a password to a migration.
 */
@Component
public class AdminBootstrap {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminBootstrap(UserRepository userRepository, PasswordEncoder passwordEncoder,
                          @Value("${app.admin.email:}") String email,
                          @Value("${app.admin.password:}") String password) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void createAdminIfConfigured() {
        if (email.isBlank() || password.isBlank()) {
            if (userRepository.countByRole(Role.ADMIN) == 0) {
                log.warn("No ADMIN user exists. Set ADMIN_EMAIL and ADMIN_PASSWORD "
                        + "to create the first one on startup.");
            }
            return;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (password.length() < 8) {
            log.warn("ADMIN_PASSWORD must be at least 8 characters; admin was not created.");
            return;
        }
        if (userRepository.existsByEmail(normalizedEmail)) {
            log.info("User {} already exists; bootstrap admin was skipped.", normalizedEmail);
            return;
        }

        userRepository.save(new User(
                normalizedEmail,
                passwordEncoder.encode(password),
                Role.ADMIN));
        log.info("Created bootstrap ADMIN user {}.", normalizedEmail);
    }
}
