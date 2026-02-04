package com.fomag.prestadores.config;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Permite compatibilidad temporal: si la contraseña en BD es BCrypt se valida con hash;
 * si no empieza por "$2" se compara en texto plano. Úsalo solo durante migración.
 */
public class PlainOrBcryptPasswordEncoder implements PasswordEncoder {
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(12);

    @Override
    public String encode(CharSequence rawPassword) {
        return bcrypt.encode(rawPassword);
    }

    @Override
    public boolean matches(CharSequence rawPassword, String stored) {
        if (stored == null) return false;
        if (stored.startsWith("$2a$") || stored.startsWith("$2b$") || stored.startsWith("$2y$")) {
            return bcrypt.matches(rawPassword, stored);
        }
        return stored.contentEquals(rawPassword);
    }
}
