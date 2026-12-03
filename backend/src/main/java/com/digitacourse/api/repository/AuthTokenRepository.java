package com.digitacourse.api.repository;

import com.digitacourse.api.domain.AuthToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthTokenRepository extends JpaRepository<AuthToken, UUID> {

    Optional<AuthToken> findByTokenHashAndType(String tokenHash, AuthToken.Type type);

    @Modifying
    @Query("""
            update AuthToken token
               set token.usedAt = :now
             where token.userId = :userId
               and token.type = :type
               and token.usedAt is null
            """)
    int invalidateOpenTokens(
            @Param("userId") UUID userId,
            @Param("type") AuthToken.Type type,
            @Param("now") Instant now);
}
