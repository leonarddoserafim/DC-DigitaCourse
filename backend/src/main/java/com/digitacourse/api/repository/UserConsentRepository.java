package com.digitacourse.api.repository;

import com.digitacourse.api.domain.UserConsent;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserConsentRepository extends JpaRepository<UserConsent, UUID> {

    List<UserConsent> findByUserIdOrderByAcceptedAtDesc(UUID userId);

    boolean existsByUserIdAndKindAndVersion(UUID userId, String kind, String version);
}
