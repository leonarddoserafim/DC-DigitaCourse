package com.digitacourse.api.security;

import com.digitacourse.api.domain.AuthToken;
import com.digitacourse.api.repository.AuthTokenRepository;
import com.digitacourse.api.web.ApiException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthTokenService {

    private final AuthTokenRepository tokenRepository;

    public AuthTokenService(AuthTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Transactional
    public String issue(UUID userId, AuthToken.Type type, String targetEmail, Duration ttl) {
        Instant now = Instant.now();
        tokenRepository.invalidateOpenTokens(userId, type, now);
        String raw = TokenHasher.randomToken();
        AuthToken token = new AuthToken();
        token.setUserId(userId);
        token.setType(type);
        token.setTokenHash(TokenHasher.sha256(raw));
        token.setTargetEmail(targetEmail);
        token.setCreatedAt(now);
        token.setExpiresAt(now.plus(ttl));
        tokenRepository.save(token);
        return raw;
    }

    @Transactional
    public AuthToken consume(String raw, AuthToken.Type type) {
        if (raw == null || raw.isBlank()) {
            throw ApiException.badRequest("Token inválido ou expirado.");
        }
        AuthToken token = tokenRepository
                .findByTokenHashAndType(TokenHasher.sha256(raw), type)
                .orElseThrow(() -> ApiException.badRequest("Token inválido ou expirado."));
        if (!token.isUsable(Instant.now())) {
            throw ApiException.badRequest("Token inválido ou expirado.");
        }
        token.setUsedAt(Instant.now());
        tokenRepository.save(token);
        return token;
    }
}
