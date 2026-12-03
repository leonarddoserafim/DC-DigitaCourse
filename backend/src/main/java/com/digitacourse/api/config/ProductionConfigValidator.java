package com.digitacourse.api.config;

import jakarta.annotation.PostConstruct;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("prod")
public class ProductionConfigValidator {

    private static final Logger log = LoggerFactory.getLogger(ProductionConfigValidator.class);
    private static final int MIN_SECRET_BYTES = 32;

    private final String jwtSecret;
    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private final String corsOrigins;
    private final boolean demoEnabled;
    private final boolean demoAllowed;
    private final boolean openapiEnabled;
    private final String mailMode;
    private final String mailHost;
    private final String mailFrom;
    private final String appBaseUrl;

    public ProductionConfigValidator(
            @Value("${app.jwt.secret:}") String jwtSecret,
            @Value("${spring.datasource.url:}") String dbUrl,
            @Value("${spring.datasource.username:}") String dbUser,
            @Value("${spring.datasource.password:}") String dbPassword,
            @Value("${app.cors.allowed-origins:}") String corsOrigins,
            @Value("${app.demo.enabled:false}") boolean demoEnabled,
            @Value("${app.demo.allow-in-production:false}") boolean demoAllowed,
            @Value("${app.openapi.enabled:false}") boolean openapiEnabled,
            @Value("${app.mail.mode:log}") String mailMode,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${app.mail.from:}") String mailFrom,
            @Value("${app.mail.app-base-url:}") String appBaseUrl) {
        this.jwtSecret = jwtSecret;
        this.dbUrl = dbUrl;
        this.dbUser = dbUser;
        this.dbPassword = dbPassword;
        this.corsOrigins = corsOrigins;
        this.demoEnabled = demoEnabled;
        this.demoAllowed = demoAllowed;
        this.openapiEnabled = openapiEnabled;
        this.mailMode = mailMode;
        this.mailHost = mailHost;
        this.mailFrom = mailFrom;
        this.appBaseUrl = appBaseUrl;
    }

    @PostConstruct
    public void validate() {
        if (jwtSecret == null || jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length
                < MIN_SECRET_BYTES) {
            fail("DIGITACOURSE_JWT_SECRET deve ter pelo menos 32 bytes.");
        }
        String normalizedSecret = jwtSecret.toLowerCase(Locale.ROOT);
        if (normalizedSecret.contains("local-dev")
                || normalizedSecret.contains("change-before-production")
                || normalizedSecret.contains("test-secret")) {
            fail("DIGITACOURSE_JWT_SECRET ainda usa o valor de desenvolvimento.");
        }

        if (isBlank(dbUrl) || !dbUrl.startsWith("jdbc:postgresql:")) {
            fail("DIGITACOURSE_DB_URL deve apontar para um PostgreSQL.");
        }
        if (isBlank(dbUser) || isBlank(dbPassword)) {
            fail("DIGITACOURSE_DB_USER e DIGITACOURSE_DB_PASSWORD são obrigatórios.");
        }

        if (isBlank(corsOrigins)) {
            fail("DIGITACOURSE_CORS_ALLOWED_ORIGINS é obrigatório.");
        }
        String normalizedOrigins = corsOrigins.toLowerCase(Locale.ROOT);
        if (normalizedOrigins.contains("localhost")
                || normalizedOrigins.contains("127.0.0.1")
                || normalizedOrigins.contains("*")) {
            fail("CORS de produção não pode aceitar localhost ou curinga.");
        }

        if (demoEnabled && !demoAllowed) {
            fail("A demonstração está desabilitada por padrão em produção. "
                    + "Defina DIGITACOURSE_DEMO_ALLOW_IN_PRODUCTION=true apenas em ambiente de avaliação.");
        }
        if (demoEnabled && demoAllowed) {
            log.warn("Demonstração explicitamente habilitada em produção; "
                    + "use somente em ambiente temporário de avaliação.");
        }

        if (openapiEnabled) {
            fail("Swagger/OpenAPI deve ficar desabilitado em produção.");
        }

        if ("smtp".equalsIgnoreCase(mailMode)) {
            if (isBlank(mailHost) || isBlank(mailFrom)) {
                fail("Com app.mail.mode=smtp, configure DIGITACOURSE_MAIL_HOST e DIGITACOURSE_MAIL_FROM.");
            }
        } else if (!"log".equalsIgnoreCase(mailMode)) {
            fail("app.mail.mode deve ser smtp ou log.");
        } else {
            log.warn("E-mails em produção estão em modo log; configure SMTP para uso real.");
        }

        if (isBlank(appBaseUrl) || !appBaseUrl.startsWith("https://")) {
            fail("DIGITACOURSE_APP_BASE_URL deve ser uma URL https pública.");
        }
    }

    private void fail(String message) {
        throw new IllegalStateException("Configuração de produção inválida: " + message);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
