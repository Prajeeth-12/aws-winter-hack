package com.blanketrun.auth.service;

import com.blanketrun.auth.dto.AuthResponse;
import com.blanketrun.auth.dto.LoginRequest;
import com.blanketrun.auth.dto.RefreshTokenRequest;
import com.blanketrun.auth.dto.RegisterRequest;

public interface AuthService {
    AuthResponse login(LoginRequest request);

    AuthResponse register(RegisterRequest request);

    AuthResponse refresh(RefreshTokenRequest request);

    void logout(RefreshTokenRequest request);
}
