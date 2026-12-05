package com.trustpay.guardian.config;

import com.trustpay.guardian.user.Role;
import com.trustpay.guardian.user.User;
import com.trustpay.guardian.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bootstraps initial staff personas (Administrator & Fraud Analyst) if not already present.
 * Customer accounts are created strictly when real users register on the portal.
 */
@Component
@Profile({"dev", "local", "render", "xampp"})
public class DevDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    public DevDataSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AppProperties appProperties) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public void run(String... args) {
        String rawSeedPassword = appProperties.getSeed().getPassword();
        if (rawSeedPassword == null || rawSeedPassword.isBlank()) {
            rawSeedPassword = "DemoSeedPassword123!";
        }
        String seedPasswordHash = passwordEncoder.encode(rawSeedPassword);

        if (!userRepository.existsByEmail("admin@trustpay.internal")) {
            User admin = new User(
                    "System Administrator",
                    "admin@trustpay.internal",
                    "9999900001",
                    seedPasswordHash,
                    Role.ADMIN
            );
            userRepository.save(admin);
            log.info("Bootstrapped Administrator account: admin@trustpay.internal");
        }

        if (!userRepository.existsByEmail("analyst@trustpay.internal")) {
            User analyst = new User(
                    "Senior Fraud Analyst",
                    "analyst@trustpay.internal",
                    "9999900002",
                    seedPasswordHash,
                    Role.FRAUD_ANALYST
            );
            userRepository.save(analyst);
            log.info("Bootstrapped Fraud Analyst account: analyst@trustpay.internal");
        }
    }
}
