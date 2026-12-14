package com.aurelia.hotel.controller;



import com.aurelia.hotel.persistence.User;
import com.aurelia.hotel.persistence.UserRepository;
import com.aurelia.hotel.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
@CrossOrigin("*")
public class AuthController {


    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtUtil jwtUtil
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }
    // 🔥 LOGIN
    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody User req) {

        User user = userRepository.findByUsername(req.getUsername())
                .orElse(null);

        Map<String, Object> res = new HashMap<>();

        if (user != null && user.isEnabled()
                && passwordEncoder.matches(req.getPassword(), user.getPassword())) {

            String token = jwtUtil.generateToken(
                    user.getUsername(),
                    user.getRole()
            );

            res.put("token", token);
            res.put("role", user.getRole());
            res.put("username", user.getUsername());

        } else {
            res.put("error", "Invalid credentials");
        }

        return res;
    }
}