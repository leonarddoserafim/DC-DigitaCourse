package com.digitacourse.api.security;

import com.digitacourse.api.domain.AuthSession;
import com.digitacourse.api.domain.RefreshToken;
import com.digitacourse.api.domain.UserAccount;
import com.digitacourse.api.repository.AuthSessionRepository;
import com.digitacourse.api.repository.RefreshTokenRepository;
import com.digitacourse.api.repository.UserRepository;
import com.digitacourse.api.web.ApiException;
import com.digitacourse.api.web.dto.SessionView;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthSessionService {

    private static final Logger log = LoggerFactory.getLogger(AuthSessionService.class);

    private final AuthSessionRepository sessionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final Duration refreshDuration;

    public AuthSessionService(
            AuthSessionRepository sessionRepository,
            RefreshTokenRepository refreshTokenRepository,
            UserRepository userRepository,
            @Value("${app.jwt.refresh-token-days:30}") long refreshTokenDays) {
        this.sessionRepository = sessionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.refreshDuration = Duration.ofDays(Math.max(1, refreshTokenDays));
    }

    @Transactional
    public IssuedSession create(UserAccount user, String userAgent, String ip) {
        Instant now = Instant.now();
        AuthSession session = new AuthSession();
        session.setUserId(user.getId());
        session.setCreatedAt(now);
        session.setLastUsedAt(now);
        session.setExpiresAt(now.plus(refreshDuration));
        session.setUserAgent(trim(userAgent, 255));
        session.setIp(trim(ip, 64));
        sessionRepository.save(session);

        String rawToken = issueRefreshToken(session, now.plus(refreshDuration));
        return new IssuedSession(session, rawToken);
    }

    @Transactional(noRollbackFor = ApiException.class)
    public IssuedSession rotate(String rawToken, String userAgent, String ip) {
        if (rawToken == null || rawToken.isBlank()) {
            throw ApiException.unauthorized("Sessão expirada. Entre novamente.");
        }

        Instant now = Instant.now();
        RefreshToken current = refreshTokenRepository
                .findByTokenHash(TokenHasher.sha256(rawToken))
                .orElseThrow(() -> ApiException.unauthorized("Sessão expirada. Entre novamente."));

        AuthSession session = sessionRepository.findById(current.getSessionId())
                .orElseThrow(() -> ApiException.unauthorized("Sessão expirada. Entre novamente."));

        if (current.isConsumed()) {
            session.setRevokedAt(now);
            sessionRepository.save(session);
            refreshTokenRepository.revokeAllBySessionId(session.getId(), now);
            log.warn("Reuso de refresh token detectado para a sessão {}", session.getId());
            throw ApiException.unauthorized("Sessão encerrada por segurança. Entre novamente.");
        }

        if (!session.isActive(now) || !current.getExpiresAt().isAfter(now)) {
            session.setRevokedAt(now);
            sessionRepository.save(session);
            throw ApiException.unauthorized("Sessão expirada. Entre novamente.");
        }

        current.setRevokedAt(now);
        session.setLastUsedAt(now);
        session.setExpiresAt(now.plus(refreshDuration));
        session.setUserAgent(trim(userAgent, 255));
        session.setIp(trim(ip, 64));
        sessionRepository.save(session);

        String nextRaw = issueRefreshToken(session, session.getExpiresAt());
        RefreshToken next = refreshTokenRepository
                .findByTokenHash(TokenHasher.sha256(nextRaw))
                .orElseThrow(() -> new IllegalStateException("Refresh token recém-criado não encontrado."));
        current.setReplacedBy(next.getId());
        refreshTokenRepository.save(current);

        return new IssuedSession(session, nextRaw);
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(TokenHasher.sha256(rawToken)).ifPresent(token -> {
            Instant now = Instant.now();
            refreshTokenRepository.revokeAllBySessionId(token.getSessionId(), now);
            sessionRepository.findById(token.getSessionId()).ifPresent(session -> {
                session.setRevokedAt(now);
                sessionRepository.save(session);
            });
        });
    }

    @Transactional
    public void revokeAll(UUID userId) {
        Instant now = Instant.now();
        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Sessão expirada. Entre novamente."));
        user.setSessionVersion(user.getSessionVersion() + 1);
        userRepository.save(user);
        sessionRepository.revokeAllByUserId(userId, now);
    }

    @Transactional
    public void revokeSession(UUID userId, UUID sessionId) {
        AuthSession session = sessionRepository.findByIdAndUserId(sessionId, userId)
                .orElseThrow(() -> ApiException.notFound("Sessão não encontrada."));
        if (session.getRevokedAt() == null) {
            session.setRevokedAt(Instant.now());
            sessionRepository.save(session);
            refreshTokenRepository.revokeAllBySessionId(sessionId, Instant.now());
        }
    }

    @Transactional(readOnly = true)
    public List<SessionView> list(UUID userId, UUID currentSessionId) {
        Instant now = Instant.now();
        return sessionRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .filter(session -> session.isActive(now))
                .map(session -> new SessionView(
                        session.getId(),
                        session.getCreatedAt(),
                        session.getLastUsedAt(),
                        session.getExpiresAt(),
                        session.getIp(),
                        session.getUserAgent(),
                        session.getId().equals(currentSessionId)))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isActive(UserAccount user, UUID sessionId, int tokenSessionVersion) {
        if (tokenSessionVersion != user.getSessionVersion()) {
            return false;
        }
        return sessionRepository.findById(sessionId)
                .filter(session -> session.getUserId().equals(user.getId()))
                .filter(session -> session.isActive(Instant.now()))
                .isPresent();
    }

    @Transactional
    public void revokeForDemoReset(UUID userId) {
        Instant now = Instant.now();
        sessionRepository.revokeAllByUserId(userId, now);
    }

    private String issueRefreshToken(AuthSession session, Instant expiresAt) {
        String raw = TokenHasher.randomToken();
        RefreshToken token = new RefreshToken();
        token.setSessionId(session.getId());
        token.setTokenHash(TokenHasher.sha256(raw));
        token.setCreatedAt(Instant.now());
        token.setExpiresAt(expiresAt);
        refreshTokenRepository.save(token);
        return raw;
    }

    private String trim(String value, int max) {
        if (value == null) {
            return null;
        }
        String clean = value.trim();
        return clean.length() > max ? clean.substring(0, max) : clean;
    }

    public record IssuedSession(AuthSession session, String refreshToken) {
    }
}
