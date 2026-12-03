package com.digitacourse.api.repository;

import com.digitacourse.api.domain.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Modifying
    @Query("""
            update RefreshToken token
               set token.revokedAt = :now
             where token.sessionId = :sessionId
               and token.revokedAt is null
            """)
    int revokeAllBySessionId(@Param("sessionId") UUID sessionId, @Param("now") Instant now);
}
