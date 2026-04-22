package com.fomag.prestadores.evaluation;

import com.fomag.prestadores.user.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.text.Normalizer;
import java.util.Locale;

public final class EvaluationAuthUtils {

    private EvaluationAuthUtils() {
    }

    public static boolean isAdmin(Authentication auth) {
        if (auth == null) {
            return false;
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof User user) {
            return isAdminValue(user.getCargo());
        }
        for (GrantedAuthority authority : auth.getAuthorities()) {
            if (isAdminValue(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAdminValue(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .trim();
        return normalized.startsWith("admin") || normalized.contains("role_admin");
    }
}
