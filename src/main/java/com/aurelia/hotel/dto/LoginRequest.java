package com.aurelia.hotel.dto;

public record LoginRequest(
        String username,
        String password
) {}