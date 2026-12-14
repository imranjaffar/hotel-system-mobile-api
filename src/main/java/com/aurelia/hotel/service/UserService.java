package com.aurelia.hotel.service;


import com.aurelia.hotel.persistence.User;
import com.aurelia.hotel.persistence.UserRepository;
import com.aurelia.hotel.dto.UserDto;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class UserService {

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

    // 🔥 CREATE USER
    public User createUser(User user) {
        if (user.getUsername() == null || user.getUsername().isBlank()) {
            throw new IllegalArgumentException("Username is required");
        }
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new IllegalArgumentException("Password is required");
        }
        if (!hotelOperationsService.isKnownRole(user.getRole())) {
            throw new IllegalArgumentException("Role is not recognized");
        }
        if (repo.findByUsername(user.getUsername()).isPresent()) {
            throw new IllegalArgumentException("User with this name already exists");
        }
        user.setRole(user.getRole().trim().toUpperCase(java.util.Locale.ROOT));
        user.setPassword(encoder.encode(user.getPassword()));
        return repo.save(user);
    }

    // 🔥 LOGIN
    public User login(String username, String password) {

        Optional<User> userOpt = repo.findByUsername(username);

        if (userOpt.isPresent()) {

            User user = userOpt.get();

            if (encoder.matches(password, user.getPassword())) {

                user.setLastLogin(LocalDateTime.now());
                repo.save(user);

                return user;
            }
        }

        return null;
    }

    // 🔥 GET ALL USERS
    public java.util.List<UserDto> getAllUsers() {
        return repo.findAll()
            .stream()
            .map(UserService::toDto)
            .toList();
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

    public UserDto toUserDto(User user) {
        return toDto(user);
    }

    private static UserDto toDto(User user) {
        return new UserDto(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                user.isEnabled(),
                user.getLastLogin(),
                user.getCreatedAt());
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


    public String changePassword(String username, String oldPassword, String newPassword) {

        User user = repo.findByUsername(username).orElse(null);

        if (user == null) {
            return "User not found";
        }

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

        // check old password
        if (!encoder.matches(oldPassword, user.getPassword())) {
            return "Old password is incorrect";
        }

        // update new password
        user.setPassword(encoder.encode(newPassword));
        repo.save(user);

        return "Password changed successfully";
    }

}
