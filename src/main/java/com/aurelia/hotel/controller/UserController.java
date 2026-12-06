package com.aurelia.hotel.controller;



import com.aurelia.hotel.model.ChangePasswordRequest;
import com.aurelia.hotel.persistence.User;
import com.aurelia.hotel.security.JwtUtil;
import com.aurelia.hotel.service.UserService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
    public User create(@RequestBody User user) {
        return service.createUser(user);
    }



    // 🔥 GET ALL USERS
    @GetMapping
    public List<User> getAll() {
        return service.getAllUsers();
    }

    // 🔥 ENABLE / DISABLE
    @PostMapping("/status")
    public User updateStatus(
            @RequestParam Long id,
            @RequestParam boolean enabled
    ) {
        return service.toggleStatus(id, enabled);
    }

    @PostMapping("/enable/{id}")
    public User enableUser(
            @PathVariable Long id) {

       return service.toggleStatus(id, true);

    }

    @PostMapping("/disable/{id}")
    public User disableUser(
            @PathVariable Long id) {
        return service.toggleStatus(id, false);
    }

    @PostMapping("/change-password")
    public String changePassword(@RequestBody ChangePasswordRequest req,
                                 @RequestHeader("Authorization") String token) {
        String username = jwtUtil.extractUsername(token.substring(7));

        return service.changePassword(username, req.oldPassword, req.newPassword);
    }


}