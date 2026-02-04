package com.fomag.prestadores.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String accessToken;
    private UserPayload user;

    @Getter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserPayload {
        private Long id;
        private String nombre;
        private String usuario;
        private String cargo;
        private String departamento1;
        private String departamento2;
    }
}
