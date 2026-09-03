package com.pushprajjaiswal.fittracker.auth.service;

import com.pushprajjaiswal.fittracker.auth.dto.AuthResponse;
import com.pushprajjaiswal.fittracker.auth.dto.LoginRequest;
import com.pushprajjaiswal.fittracker.auth.dto.RefreshTokenRequest;
import com.pushprajjaiswal.fittracker.auth.dto.RegisterRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshTokenRequest request);

    void logout(RefreshTokenRequest request);
}
