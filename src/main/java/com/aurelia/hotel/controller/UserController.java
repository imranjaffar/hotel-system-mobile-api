package com.aurelia.hotel.controller;



import com.aurelia.hotel.model.ChangePasswordRequest;
import com.aurelia.hotel.persistence.User;
import com.aurelia.hotel.security.JwtUtil;
import com.aurelia.hotel.service.UserService;
import com.aurelia.hotel.dto.UserDto;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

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
    public List<UserDto> getAll() {
        return service.getAllUsers();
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
    public String changePassword(@RequestBody ChangePasswordRequest req,
                                 @RequestHeader("Authorization") String token) {
        String username = jwtUtil.extractUsername(token.substring(7));

        return service.changePassword(username, req.oldPassword, req.newPassword);
    }


}