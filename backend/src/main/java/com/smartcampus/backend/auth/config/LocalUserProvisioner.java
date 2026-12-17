package com.smartcampus.backend.auth.config;

import com.smartcampus.backend.user.entity.Role;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.RoleRepository;
import com.smartcampus.backend.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Optional local-development account provisioner.
 * Inactive unless Spring profile 'dev' is active AND app.dev-provisioner.enabled=true
 * with explicit DEV_PROVISIONER_EMAIL and DEV_PROVISIONER_PASSWORD environment variables.
 */
@Component
@Profile("dev")
@ConditionalOnProperty(prefix = "app.dev-provisioner", name = "enabled", havingValue = "true")
public class LocalUserProvisioner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(LocalUserProvisioner.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final String fullName;
    private final RoleName roleName;

    public LocalUserProvisioner(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.dev-provisioner.email:}") String email,
            @Value("${app.dev-provisioner.password:}") String password,
            @Value("${app.dev-provisioner.full-name:Campus Administrator}") String fullName,
            @Value("${app.dev-provisioner.role:SUPER_ADMIN}") RoleName roleName
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
        this.roleName = roleName;
    }

    @Override
    public void run(String... args) {
        if (email.isBlank() || password.isBlank()) {
            log.warn("Dev provisioner enabled, but DEV_PROVISIONER_EMAIL or DEV_PROVISIONER_PASSWORD is empty. Skipping.");
            return;
        }

        String normalizedEmail = email.trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            return;
        }

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role not found in database: " + roleName));

        User user = User.builder()
                .fullName(fullName.trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(password))
                .role(role)
                .enabled(true)
                .accountNonLocked(true)
                .build();

        userRepository.save(user);
        log.info("Provisioned local development account for email={} with role={}", normalizedEmail, roleName);
    }
}
