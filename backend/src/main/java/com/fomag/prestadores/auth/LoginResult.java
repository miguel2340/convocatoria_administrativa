package com.fomag.prestadores.auth;

import com.fomag.prestadores.auth.dto.AuthResponse;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LoginResult {
    private AuthResponse payload;
    private String refreshToken;
}
