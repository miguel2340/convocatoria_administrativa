package com.fomag.prestadores.auth;

import com.fomag.prestadores.auth.dto.AuthResponse;
import com.fomag.prestadores.auth.dto.LoginRequest;
import com.fomag.prestadores.auth.dto.TokenRefreshResponse;
import com.fomag.prestadores.token.RefreshToken;
import com.fomag.prestadores.token.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String REFRESH_COOKIE = "refreshToken";

    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                              HttpServletRequest servletRequest,
                                              HttpServletResponse servletResponse) {
        LoginResult result = authService.login(
                request,
                servletRequest.getRemoteAddr(),
                servletRequest.getHeader("User-Agent"));

        if (result.getRefreshToken() != null) {
            ResponseCookie cookie = refreshCookie(result.getRefreshToken(), true);
            servletResponse.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        }

        return ResponseEntity.ok(result.getPayload());
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenRefreshResponse> refresh(HttpServletRequest request,
                                                        HttpServletResponse response,
                                                        @CookieValue(value = REFRESH_COOKIE, required = false) String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BadCredentialsException("Refresh token faltante");
        }

        Optional<RefreshToken> tokenOpt = refreshTokenService.findActive(refreshToken);
        if (tokenOpt.isEmpty()) {
            throw new BadCredentialsException("Refresh token inválido");
        }

        String newAccess = authService.refresh(tokenOpt.get());
        ResponseCookie cookie = refreshCookie(refreshToken, true);
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ResponseEntity.ok(new TokenRefreshResponse(newAccess));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse response,
                                       @CookieValue(value = REFRESH_COOKIE, required = false) String refreshToken) {
        if (refreshToken != null) {
            refreshTokenService.findActive(refreshToken).ifPresent(refreshTokenService::revoke);
        }
        ResponseCookie expired = refreshCookie("expired", false);
        response.addHeader(HttpHeaders.SET_COOKIE, expired.toString());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    private ResponseCookie refreshCookie(String token, boolean httpOnly) {
        return ResponseCookie.from(REFRESH_COOKIE, token)
                .httpOnly(httpOnly)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(httpOnly ? 60L * 60 * 24 * 7 : 0)
                .build();
    }
}
