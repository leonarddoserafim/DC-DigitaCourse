package com.digitacourse.api.service;

import com.digitacourse.api.domain.AuditLog;
import com.digitacourse.api.repository.AuditLogRepository;
import com.digitacourse.api.security.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository repository;
    private final ClientIpResolver ipResolver;

    public AuditService(AuditLogRepository repository, ClientIpResolver ipResolver) {
        this.repository = repository;
        this.ipResolver = ipResolver;
    }

    @Transactional
    public void record(UUID userId, String action, HttpServletRequest request, String detail) {
        AuditLog log = new AuditLog();
        log.setUserId(userId);
        log.setAction(action);
        log.setDetail(detail);
        log.setCreatedAt(Instant.now());
        if (request != null) {
            log.setIp(ipResolver.resolve(request));
            log.setUserAgent(trim(request.getHeader("User-Agent"), 255));
        }
        repository.save(log);
    }

    private String trim(String value, int max) {
        if (value == null) {
            return null;
        }
        String clean = value.trim();
        return clean.length() > max ? clean.substring(0, max) : clean;
    }
}
