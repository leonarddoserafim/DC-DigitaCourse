package com.digitacourse.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digitacourse.api.support.ApiIntegrationTestSupport;
import com.fasterxml.jackson.databind.JsonNode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class OpenApiContractTest extends ApiIntegrationTestSupport {

    @Test
    @DisplayName("a especificação OpenAPI cobre os endpoints, o Bearer e os erros")
    void especificacaoCobreContratosPrincipais() throws Exception {
        String raw = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        JsonNode spec = objectMapper.readTree(raw);
        assertThat(spec.path("info").path("title").asText()).isEqualTo("DigitaCourse API");
        assertThat(spec.path("components").path("securitySchemes").path("bearerAuth")
                .path("scheme").asText()).isEqualTo("bearer");
        assertThat(spec.path("components").path("securitySchemes").path("bearerAuth")
                .path("bearerFormat").asText()).isEqualTo("JWT");

        List<String> expectedPaths = List.of(
                "/api/auth/login",
                "/api/auth/signup",
                "/api/auth/demo",
                "/api/auth/refresh",
                "/api/auth/logout",
                "/api/auth/verify-email",
                "/api/auth/forgot-password",
                "/api/auth/reset-password",
                "/api/auth/confirm-email-change",
                "/api/me",
                "/api/me/sessions",
                "/api/me/sessions/{sessionId}",
                "/api/me/password",
                "/api/me/email",
                "/api/me/export",
                "/api/me/consents",
                "/api/me/verify-email/resend",
                "/api/me/restore-demo",
                "/api/me/reset-progress",
                "/api/catalog",
                "/api/health",
                "/api/notifications/{notificationId}/read",
                "/api/notifications/read-all",
                "/api/lessons/{lessonId}/attempts");
        assertThat(spec.path("paths").fieldNames()).toIterable()
                .containsAll(expectedPaths);

        JsonNode login = spec.path("paths").path("/api/auth/login").path("post");
        assertThat(login.path("responses").has("400")).isTrue();
        assertThat(login.path("responses").has("401")).isTrue();
        assertThat(login.path("responses").has("429")).isTrue();
        assertThat(login.path("responses").path("400").path("content")
                .path("application/json").path("schema").path("properties").has("message")).isTrue();

        JsonNode health = spec.path("paths").path("/api/health").path("get");
        assertThat(health.path("responses").has("401")).isFalse();

        JsonNode demo = spec.path("paths").path("/api/auth/demo").path("post");
        assertThat(demo.path("responses").has("401")).isFalse();
        assertThat(demo.path("responses").has("429")).isTrue();

        JsonNode restore = spec.path("paths").path("/api/me/restore-demo").path("post");
        assertThat(restore.path("responses").has("401")).isTrue();
        assertThat(restore.path("responses").has("429")).isTrue();

        Path output = Path.of("target", "openapi.json");
        Files.createDirectories(output.getParent());
        Files.writeString(output, objectMapper.writerWithDefaultPrettyPrinter()
                .writeValueAsString(spec));
    }
}
