package com.fomag.prestadores.auth;

import com.fomag.prestadores.auth.dto.AuthResponse;
import com.fomag.prestadores.auth.dto.LoginRequest;
import com.fomag.prestadores.config.JwtService;
import com.fomag.prestadores.token.RefreshToken;
import com.fomag.prestadores.token.RefreshTokenService;
import com.fomag.prestadores.user.User;
import com.fomag.prestadores.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    @Value("${security.jwt.refresh-enabled:true}")
    private boolean refreshEnabled;

    @Transactional
    public LoginResult login(LoginRequest request, String ip, String userAgent) {
        String normalizedUser = request.getUsername().trim().toUpperCase();
        User user = userRepository.findByUsernameIgnoreCase(normalizedUser)
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedUser, request.getPassword())
        );

        String accessToken = buildAccessToken(user);
        String refreshToken = null;
        if (refreshEnabled) {
            try {
                refreshToken = refreshTokenService.create(user, ip, userAgent);
            } catch (Exception e) {
                log.error("No se pudo crear refresh token: {}", e.getMessage(), e);
            }
        }

        AuthResponse payload = AuthResponse.builder()
                .accessToken(accessToken)
                .user(AuthResponse.UserPayload.builder()
                        .id(user.getId())
                        .nombre(user.getFullName())
                        .usuario(user.getUsername())
                        .cargo(user.getCargo())
                        .departamento1(user.getDepartamento1())
                        .departamento2(user.getDepartamento2())
                        .build())
                .build();

        return new LoginResult(payload, refreshToken);
    }

    public String refresh(RefreshToken token) {
        User user = token.getUser();
        return buildAccessToken(user);
    }

    private String buildAccessToken(User user) {
        Map<String, Object> claims = new java.util.HashMap<>();
        claims.put("username", user.getUsername());
        if (user.getFullName() != null) claims.put("nombre", user.getFullName());
        if (user.getCargo() != null) claims.put("cargo", user.getCargo());
        if (user.getDepartamento1() != null) claims.put("departamento1", user.getDepartamento1());
        if (user.getDepartamento2() != null) claims.put("departamento2", user.getDepartamento2());
        return jwtService.generateAccessToken(user.getId().toString(), claims);
    }
}
