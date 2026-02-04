package com.fomag.prestadores.token;

import com.fomag.prestadores.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    @Value("${security.jwt.refresh-token-ttl-days}")
    private long refreshTtlDays;

    private final RefreshTokenRepository repository;

    public String create(User user, String ip, String userAgent) {
        String plainToken = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken entity = new RefreshToken();
        entity.setUser(user);
        entity.setTokenHash(hash(plainToken));
        entity.setExpiresAt(OffsetDateTime.now().plus(refreshTtlDays, ChronoUnit.DAYS));
        entity.setIssuedIp(ip);
        entity.setUserAgent(userAgent);
        repository.save(entity);
        return plainToken;
    }

    public Optional<RefreshToken> findActive(String plainToken) {
        return repository.findByTokenHash(hash(plainToken))
                .filter(RefreshToken::isActive);
    }

    @Transactional
    public void revoke(RefreshToken token) {
        token.setRevokedAt(OffsetDateTime.now());
        repository.save(token);
    }

    @Transactional
    public void revokeAll(User user) {
        repository.deleteByUser_Id(user.getId());
    }

    private String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
