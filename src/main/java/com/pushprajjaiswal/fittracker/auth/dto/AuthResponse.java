package com.pushprajjaiswal.fittracker.auth.dto;

import com.pushprajjaiswal.fittracker.user.dto.UserResponse;

public record AuthResponse(String accessToken, String refreshToken, long expiresIn, UserResponse user) {
}
