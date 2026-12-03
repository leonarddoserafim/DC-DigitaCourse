package com.digitacourse.api.service;

import com.digitacourse.api.domain.UserConsent;
import com.digitacourse.api.repository.UserConsentRepository;
import com.digitacourse.api.web.dto.ConsentView;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsentService {

    public static final String TERMS = "TERMS";
    public static final String PRIVACY = "PRIVACY";

    private final UserConsentRepository repository;
    private final String termsVersion;
    private final String privacyVersion;
    private final String privacyContact;

    public ConsentService(
            UserConsentRepository repository,
            @Value("${app.legal.terms-version:2026.1}") String termsVersion,
            @Value("${app.legal.privacy-version:2026.1}") String privacyVersion,
            @Value("${app.legal.privacy-contact:privacidade@digitacourse.com}") String privacyContact) {
        this.repository = repository;
        this.termsVersion = termsVersion;
        this.privacyVersion = privacyVersion;
        this.privacyContact = privacyContact;
    }

    @Transactional
    public void recordCurrent(UUID userId, String ip) {
        recordIfMissing(userId, TERMS, termsVersion, ip);
        recordIfMissing(userId, PRIVACY, privacyVersion, ip);
    }

    @Transactional
    public List<ConsentView> list(UUID userId) {
        return repository.findByUserIdOrderByAcceptedAtDesc(userId).stream()
                .map(this::view)
                .toList();
    }

    public String termsVersion() {
        return termsVersion;
    }

    public String privacyVersion() {
        return privacyVersion;
    }

    public String privacyContact() {
        return privacyContact;
    }

    private void recordIfMissing(UUID userId, String kind, String version, String ip) {
        if (repository.existsByUserIdAndKindAndVersion(userId, kind, version)) {
            return;
        }
        UserConsent consent = new UserConsent();
        consent.setUserId(userId);
        consent.setKind(kind);
        consent.setVersion(version);
        consent.setAcceptedAt(Instant.now());
        consent.setIp(ip);
        repository.save(consent);
    }

    private ConsentView view(UserConsent consent) {
        return new ConsentView(
                consent.getId(),
                consent.getKind(),
                consent.getVersion(),
                consent.getAcceptedAt());
    }
}
