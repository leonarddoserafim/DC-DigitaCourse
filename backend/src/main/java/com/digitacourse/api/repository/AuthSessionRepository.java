package com.digitacourse.api.repository;

import com.digitacourse.api.domain.AuthSession;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {

    List<AuthSession> findByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<AuthSession> findByIdAndUserId(UUID id, UUID userId);

    @Modifying
    @Query("""
            update AuthSession session
               set session.revokedAt = :now
             where session.userId = :userId
               and session.revokedAt is null
            """)
    int revokeAllByUserId(@Param("userId") UUID userId, @Param("now") Instant now);
}
