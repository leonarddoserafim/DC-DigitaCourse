package com.digitacourse.api.security;

import com.digitacourse.api.domain.UserAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey key;
    private final Duration accessExpiration;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-token-minutes:15}") long accessTokenMinutes) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "O segredo JWT deve ter pelo menos 32 bytes. Defina DIGITACOURSE_JWT_SECRET.");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessExpiration = Duration.ofMinutes(Math.max(1, accessTokenMinutes));
    }

    public String createAccessToken(UserAccount user, UUID sessionId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("name", user.getName())
                .claim("sid", sessionId.toString())
                .claim("ver", user.getSessionVersion())
                .claim("typ", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessExpiration)))
                .signWith(key)
                .compact();
    }

    public AccessClaims readAccessToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        if (!"access".equals(claims.get("typ", String.class))) {
            throw new IllegalArgumentException("Tipo de token inválido.");
        }

        String sessionId = claims.get("sid", String.class);
        if (sessionId == null) {
            throw new IllegalArgumentException("Sessão ausente no token.");
        }

        Integer version = claims.get("ver", Integer.class);
        return new AccessClaims(
                UUID.fromString(claims.getSubject()),
                UUID.fromString(sessionId),
                version == null ? 0 : version);
    }

    public long accessTokenSeconds() {
        return accessExpiration.toSeconds();
    }

    public record AccessClaims(UUID userId, UUID sessionId, int sessionVersion) {
    }
}
