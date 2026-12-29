package com.aurelia.hotel.security;


import com.aurelia.hotel.model.DefaultUser;
import com.aurelia.hotel.persistence.User;
import com.aurelia.hotel.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.aurelia.hotel.persistence.User;
import com.aurelia.hotel.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Value("${app.manager.username}")
    private String managerUsername;

    @Value("${app.manager.password}")
    private String managerPassword;

    @Value("${app.reception.username}")
    private String receptionUsername;

    @Value("${app.reception.password}")
    private String receptionPassword;

    @Value("${app.housekeeping.username}")
    private String housekeepingUsername;

    @Value("${app.housekeeping.password}")
    private String housekeepingPassword;

    @Value("${app.accountant.username}")
    private String accountantUsername;

    @Value("${app.accountant.password}")
    private String accountantPassword;

    public DataInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        List<DefaultUser> defaultUsers = List.of(
                new DefaultUser(
                        adminUsername,
                        adminPassword,
                        "ADMIN"
                ),
                new DefaultUser(
                        managerUsername,
                        managerPassword,
                        "MANAGER"
                ),
                new DefaultUser(
                        receptionUsername,
                        receptionPassword,
                        "RECEPTION"
                ),
                new DefaultUser(
                        housekeepingUsername,
                        housekeepingPassword,
                        "HOUSEKEEPING"
                ),
                new DefaultUser(
                        accountantUsername,
                        accountantPassword,
                        "ACCOUNTANT"
                )
        );

        for (DefaultUser defaultUser : defaultUsers) {
            createIfMissing(defaultUser);
        }

        log.info("Default user initialization completed.");
    }

    private void createIfMissing(DefaultUser defaultUser) {

        String username = defaultUser.username();

        if (username == null || username.isBlank()) {
            throw new IllegalStateException(
                    "Default username is missing for role "
                            + defaultUser.role()
            );
        }

        username = username.trim();

        if (userRepository.existsByUsername(username)) {

            log.info(
                    "User '{}' already exists. Skipping.",
                    username
            );

            return;
        }

        String password = defaultUser.password();

        if (password == null || password.length() < 12) {
            throw new IllegalStateException(
                    "Default password must contain at least 12 characters for role "
                            + defaultUser.role()
            );
        }

        User user = new User();

        user.setUsername(username);

        user.setPassword(
                passwordEncoder.encode(password)
        );

        user.setRole(defaultUser.role());

        user.setEnabled(true);

        userRepository.save(user);

        log.info(
                "Created default user '{}' with role '{}'",
                username,
                defaultUser.role()
        );
    }
}