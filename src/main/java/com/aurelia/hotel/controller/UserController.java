package com.aurelia.hotel.controller;



import com.aurelia.hotel.model.ChangePasswordRequest;
import com.aurelia.hotel.persistence.User;
import com.aurelia.hotel.security.JwtUtil;
import com.aurelia.hotel.service.UserService;
import com.aurelia.hotel.utility.PaginationSupport;
import com.aurelia.hotel.dto.UserDto;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/users")
@CrossOrigin("*")
public class UserController {

    private final UserService service;
    private final JwtUtil jwtUtil;


    public UserController(UserService service, JwtUtil jwtUtil) {
        this.service = service;
        this.jwtUtil = jwtUtil;
    }

    // 🔥 CREATE USER
    @PostMapping("/create")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'administration.manage')")
    public UserDto create(@RequestBody User user) {
        return service.toUserDto(service.createUser(user));
    }



    // 🔥 GET ALL USERS
    @GetMapping
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'administration.manage')")
    public Object getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "") String status
    ) {
        if (size > PaginationSupport.MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size must not exceed " + PaginationSupport.MAX_PAGE_SIZE);
        }
        return service.getAllUsers(
                search,
                status,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
    }

    // 🔥 ENABLE / DISABLE
    @PostMapping("/status")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'administration.manage')")
    public UserDto updateStatus(
            @RequestParam Long id,
            @RequestParam boolean enabled
    ) {
        return service.toUserDto(service.toggleStatus(id, enabled));
    }

    @PostMapping("/enable/{id}")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'administration.manage')")
    public UserDto enableUser(
            @PathVariable Long id) {

       return service.toUserDto(service.toggleStatus(id, true));

    }

    @PostMapping("/disable/{id}")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'administration.manage')")
    public UserDto disableUser(
            @PathVariable Long id) {
        return service.toUserDto(service.toggleStatus(id, false));
    }

    @PutMapping("/{id}/role")
    @PreAuthorize("@rolePermissionService.hasPermission(authentication, 'administration.manage')")
    public UserDto updateRole(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return service.toUserDto(service.updateRole(id, body.get("role")));
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(
            @RequestBody ChangePasswordRequest request,
            Authentication authentication) {

        if (authentication == null
                || !authentication.isAuthenticated()) {

            return ResponseEntity.status(
                    HttpStatus.UNAUTHORIZED
            ).body(Map.of(
                    "error",
                    "Authentication required"
            ));
        }

        if (request == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Password change request is required"));
        }

        String result = service.changePassword(
                authentication.getName(),
                request.oldPassword,
                request.newPassword
        );

        if (!"Password changed successfully".equals(result)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", result));
        }

        return ResponseEntity.ok(Map.of(
                "message", result
        ));
    }


}