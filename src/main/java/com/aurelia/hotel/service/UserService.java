package com.aurelia.hotel.service;


import com.aurelia.hotel.persistence.User;
import com.aurelia.hotel.repository.UserRepository;
import com.aurelia.hotel.dto.UserDto;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.aurelia.hotel.dto.PagedResponse;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;

@Service
public class UserService {

    private static final int MIN_PASSWORD_LENGTH = 12;

    private final UserRepository repo;
    private final PasswordEncoder encoder;
    private final HotelOperationsService hotelOperationsService;

    public UserService(
            UserRepository repo,
            PasswordEncoder encoder,
            HotelOperationsService hotelOperationsService) {
        this.repo = repo;
        this.encoder = encoder;
        this.hotelOperationsService = hotelOperationsService;
    }

    public User createUser(User user) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User information is required"
            );
        }

        String username = normalizeUsername(user.getUsername());

        validatePassword(user.getPassword());

        String role = normalizeRole(user.getRole());

        validateRole(role);

        if (repo.findByUsername(username).isPresent()) {
            throw new IllegalArgumentException(
                    "User with this username already exists"
            );
        }

        user.setUsername(username);
        user.setRole(role);
        user.setPassword(
                encoder.encode(user.getPassword())
        );

        return repo.save(user);
    }

    // 🔥 LOGIN
    public User login(String username, String password) {

        if (username == null || username.isBlank()
                || password == null || password.isBlank()) {
            return null;
        }

        Optional<User> userOpt = repo.findByUsername(username.trim());

        if (userOpt.isEmpty()) {
            return null;
        }

        User user = userOpt.get();

        if (!user.isEnabled()) {
            return null;
        }

        if (!encoder.matches(password, user.getPassword())) {
            return null;
        }

        user.setLastLogin(LocalDateTime.now());

        return repo.save(user);
    }

    public PagedResponse<UserDto> getAllUsers(String search, String status, Pageable pageable) {
        String normalizedSearch = search == null ? "" : search.trim();
        String normalizedStatus = status == null ? "" : status.trim().toLowerCase(java.util.Locale.ROOT);
        Page<User> page = repo.search(normalizedSearch, normalizedStatus, pageable);
        return new PagedResponse<>(
                page.getContent().stream().map(UserService::toDto).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }

    // 🔥 ENABLE / DISABLE
    public User toggleStatus(Long id, boolean status) {
        User user = repo.findById(id).orElseThrow(() -> new java.util.NoSuchElementException("User not found"));
        user.setEnabled(status);
        return repo.save(user);
    }

    public User updateRole(Long id, String role) {
        if (!hotelOperationsService.isKnownRole(role)) {
            throw new IllegalArgumentException("Role is not recognized");
        }
        User user = repo.findById(id).orElseThrow(() -> new java.util.NoSuchElementException("User not found"));
        user.setRole(role.trim().toUpperCase(java.util.Locale.ROOT));
        return repo.save(user);
    }



    public void enableUser(Long id) {

        User user = repo.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        user.setEnabled(true);

        repo.save(user);
    }

    public void disableUser(Long id) {

        User user = repo.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        user.setEnabled(false);

        repo.save(user);
    }

    public String changePassword(
            String username,
            String oldPassword,
            String newPassword) {

        User user = repo.findByUsername(username)
                .orElseThrow(() ->
                        new java.util.NoSuchElementException(
                                "User not found"
                        ));

        if (oldPassword == null
                || !encoder.matches(
                oldPassword,
                user.getPassword())) {

            return "Old password is incorrect";
        }

        if (newPassword == null
                || newPassword.length() < 12) {

            return "New password must contain at least 12 characters";
        }

        if (encoder.matches(newPassword, user.getPassword())) {
            return "New password must differ from the old password";
        }

        user.setPassword(encoder.encode(newPassword));

        repo.save(user);

        return "Password changed successfully";
    }

//
//    private String normalizeRole(String role) {
//
//        if (role == null || role.isBlank()) {
//            throw new IllegalArgumentException("Role is required");
//        }
//
//        String normalized = role.trim()
//                .toUpperCase(java.util.Locale.ROOT);
//
//        if (normalized.startsWith("ROLE_")) {
//            normalized = normalized.substring(5);
//        }
//
//        return normalized.equals("STAFF")
//                ? "MANAGER"
//                : normalized;
//    }
//

    private String normalizeRole(String role) {

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException(
                    "Role is required"
            );
        }

        String normalized =
                role.trim().toUpperCase(Locale.ROOT);

        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring(5);
        }

        // Maintain compatibility with existing STAFF users.
        if ("STAFF".equals(normalized)) {
            return "MANAGER";
        }

        return normalized;
    }

    private void validateRole(String role) {

        if (!hotelOperationsService.isKnownRole(role)) {
            throw new IllegalArgumentException(
                    "Role is not recognized: " + role
            );
        }
    }


    @Transactional(readOnly = true)
    public UserDto toUserDto(User user) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User is required"
            );
        }

        return toDto(user);
    }

    private static UserDto toDto(User user) {

        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                user.isEnabled(),
                user.getLastLogin(),
                user.getCreatedAt()
        );
    }

    private void validatePassword(String password) {

        if (password == null
                || password.length() < MIN_PASSWORD_LENGTH) {

            throw new IllegalArgumentException(
                    "Password must contain at least 12 characters"
            );
        }
    }

    private User findUserById(Long id) {

        if (id == null) {
            throw new IllegalArgumentException(
                    "User ID is required"
            );
        }

        return repo.findById(id)
                .orElseThrow(() ->
                        new NoSuchElementException(
                                "User not found: " + id
                        )
                );
    }

    private String normalizeUsername(String username) {

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Username is required"
            );
        }

        return username.trim();
    }


}
