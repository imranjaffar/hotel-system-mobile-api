package com.aurelia.hotel.service;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;


import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service("rolePermissionService")
public class RolePermissionService {

    private final HotelOperationsService hotelOperationsService;

    public RolePermissionService(
            HotelOperationsService hotelOperationsService) {

        this.hotelOperationsService = hotelOperationsService;
    }

    public boolean hasPermission(
            Authentication authentication,
            String permission) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || permission == null
                || permission.isBlank()) {
            return false;
        }

        return authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority != null)
                .map(this::normalizeAuthority)
                .filter(hotelOperationsService::isKnownRole)
                .anyMatch(role ->
                        hotelOperationsService.hasRolePermission(
                                role,
                                permission
                        )
                );
    }

    private String normalizeAuthority(String authority) {

        String role = authority.trim()
                .toUpperCase(Locale.ROOT);

        if (role.startsWith("ROLE_")) {
            role = role.substring(5);
        }

        return role;
    }
}
