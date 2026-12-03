package com.digitacourse.api;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.digitacourse.api.config.ProductionConfigValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProductionConfigValidatorTest {

    private static final String SECRET =
            "Zx9Qm2Lp7Rt4Vw8Yb3Nc6Kd1Hf5Jg0SaEuTiOrPlKjHgFdS";
    private static final String DB_URL = "jdbc:postgresql://db.internal:5432/digitacourse";
    private static final String CORS = "https://digitacourse.com";
    private static final String APP_URL = "https://digitacourse.com";

    @Test
    @DisplayName("configuração de produção completa é aceita")
    void configuracaoValidaPassa() {
        assertThatCode(this::valid).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("segredo JWT curto ou de desenvolvimento falha rápido")
    void segredoInvalidoFalha() {
        assertThatThrownBy(() -> validator(
                        "curto", false, false, false, CORS, "smtp", "smtp.example.com", APP_URL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("pelo menos 32 bytes");

        assertThatThrownBy(() -> validator(
                        "digitacourse-local-dev-secret-key-change-before-production-2026",
                        false,
                        false,
                        false,
                        CORS,
                        "smtp",
                        "smtp.example.com",
                        APP_URL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("valor de desenvolvimento");
    }

    @Test
    @DisplayName("banco e CORS inseguros falham rápido")
    void bancoECorsInvalidosFalham() {
        assertThatThrownBy(() -> new ProductionConfigValidator(
                        SECRET,
                        "jdbc:h2:mem:test",
                        "postgres",
                        "senha",
                        CORS,
                        false,
                        false,
                        false,
                        "smtp",
                        "smtp.example.com",
                        "no-reply@digitacourse.com",
                        APP_URL)
                .validate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PostgreSQL");

        assertThatThrownBy(() -> validator(
                        SECRET, false, false, false,
                        "http://localhost:5173", "smtp", "smtp.example.com", APP_URL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("localhost");
    }

    @Test
    @DisplayName("demo em produção exige opt-in explícito")
    void demoExigeOptIn() {
        assertThatThrownBy(() -> validator(
                        SECRET, true, false, false, CORS, "smtp", "smtp.example.com", APP_URL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DIGITACOURSE_DEMO_ALLOW_IN_PRODUCTION");

        assertThatCode(() -> validator(
                        SECRET, true, true, false, CORS, "smtp", "smtp.example.com", APP_URL))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("OpenAPI e SMTP incompletos falham em produção")
    void openApiESmtpInvalidosFalham() {
        assertThatThrownBy(() -> validator(
                        SECRET, false, false, true, CORS, "smtp", "smtp.example.com", APP_URL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("desabilitado em produção");

        assertThatThrownBy(() -> validator(
                        SECRET, false, false, false, CORS, "smtp", "", APP_URL))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DIGITACOURSE_MAIL_HOST");

        assertThatThrownBy(() -> validator(
                        SECRET, false, false, false, CORS, "smtp", "smtp.example.com", "http://app"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("https");
    }

    private void valid() {
        validator(SECRET, false, false, false, CORS, "smtp", "smtp.example.com", APP_URL);
    }

    private void validator(
            String secret,
            boolean demoEnabled,
            boolean demoAllowed,
            boolean openapiEnabled,
            String cors,
            String mailMode,
            String mailHost,
            String appUrl) {
        new ProductionConfigValidator(
                        secret,
                        DB_URL,
                        "digitacourse",
                        "senha-forte",
                        cors,
                        demoEnabled,
                        demoAllowed,
                        openapiEnabled,
                        mailMode,
                        mailHost,
                        "no-reply@digitacourse.com",
                        appUrl)
                .validate();
    }
}
