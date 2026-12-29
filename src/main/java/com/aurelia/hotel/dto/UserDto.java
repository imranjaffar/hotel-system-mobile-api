package com.aurelia.hotel.dto;

import java.time.LocalDateTime;

public class UserDto {
        private Long id;
        private String username;
        private String role;
        private boolean enabled;
        private LocalDateTime lastLogin;
        private LocalDateTime createdAt;

        public UserDto() {}

        public UserDto(Long id, String username, String role, boolean enabled, LocalDateTime lastLogin, LocalDateTime createdAt) {
            this.id = id;
            this.username = username;
            this.role = role;
            this.enabled = enabled;
            this.lastLogin = lastLogin;
            this.createdAt = createdAt;
        }

        public Long id() { return id; }
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }

        public String username() { return username; }
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String role() { return role; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }

        public boolean enabled() { return enabled; }
        public boolean getEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }

        public LocalDateTime lastLogin() { return lastLogin; }
        public LocalDateTime getLastLogin() { return lastLogin; }
        public void setLastLogin(LocalDateTime lastLogin) { this.lastLogin = lastLogin; }

        public LocalDateTime createdAt() { return createdAt; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
