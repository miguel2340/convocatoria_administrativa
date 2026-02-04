package com.fomag.prestadores.nit;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NitService {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public boolean exists(String nit) {
        if (nit == null || nit.isBlank()) return false;
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM clave_nit WHERE nit = ?",
                Integer.class,
                nit
        );
        return count != null && count > 0;
    }

    @Transactional
    public void changePassword(String nit, String rawPassword) {
        if (!exists(nit)) {
            throw new IllegalArgumentException("NIT no encontrado");
        }
        String hash = passwordEncoder.encode(rawPassword);
        int updated = jdbcTemplate.update(
                "UPDATE clave_nit SET clave = ? WHERE nit = ?",
                hash, nit
        );
        if (updated == 0) {
            throw new IllegalStateException("No se pudo actualizar la clave");
        }
    }
}
