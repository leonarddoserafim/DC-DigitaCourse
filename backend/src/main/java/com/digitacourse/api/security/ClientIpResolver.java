package com.digitacourse.api.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ClientIpResolver {

    private final boolean trustForwardedHeaders;

    public ClientIpResolver(
            @Value("${app.security.trust-forwarded-headers:false}") boolean trustForwardedHeaders) {
        this.trustForwardedHeaders = trustForwardedHeaders;
    }

    public String resolve(HttpServletRequest request) {
        if (trustForwardedHeaders) {
            String forwarded = request.getHeader("Forwarded");
            if (forwarded != null && !forwarded.isBlank()) {
                String ip = firstForwardedFor(forwarded);
                if (ip != null) {
                    return ip;
                }
            }

            String xForwardedFor = request.getHeader("X-Forwarded-For");
            if (xForwardedFor != null && !xForwardedFor.isBlank()) {
                String ip = xForwardedFor.split(",")[0].trim();
                if (!ip.isEmpty()) {
                    return ip;
                }
            }

            String realIp = request.getHeader("X-Real-IP");
            if (realIp != null && !realIp.isBlank()) {
                return realIp.trim();
            }
        }

        return request.getRemoteAddr();
    }

    private String firstForwardedFor(String header) {
        for (String part : header.split(",")) {
            for (String directive : part.split(";")) {
                String value = directive.trim();
                if (!value.regionMatches(true, 0, "for=", 0, 4)) {
                    continue;
                }
                String ip = value.substring(4).trim().replace("\"", "");
                if (ip.startsWith("[")) {
                    int closing = ip.indexOf(']');
                    if (closing > 0) {
                        return ip.substring(1, closing);
                    }
                }
                int colon = ip.lastIndexOf(':');
                if (colon > 0 && ip.indexOf(':') == colon) {
                    return ip.substring(0, colon);
                }
                return ip;
            }
        }
        return null;
    }
}
