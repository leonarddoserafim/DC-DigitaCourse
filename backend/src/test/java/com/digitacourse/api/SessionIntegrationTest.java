package com.digitacourse.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digitacourse.api.support.ApiIntegrationTestSupport;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class SessionIntegrationTest extends ApiIntegrationTestSupport {

    @Test
    @DisplayName("login emite access curto e refresh rotativo")
    void loginEmiteAccessERefresh() throws Exception {
        JsonNode session = json(mockMvc.perform(post("/api/auth/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresIn").value(900)));

        String access = session.path("token").asText();
        String refresh = session.path("refreshToken").asText();
        assertThat(access).isNotBlank();
        assertThat(refresh).isNotBlank();

        JsonNode sessions = json(mockMvc.perform(authorized(get("/api/me/sessions"), access))
                .andExpect(status().isOk()));
        assertThat(sessions).hasSize(1);
        assertThat(sessions.get(0).path("current").asBoolean()).isTrue();
    }

    @Test
    @DisplayName("refresh rotaciona o token e detecta reuso")
    void refreshRotacionaEDetectaReuso() throws Exception {
        JsonNode first = json(mockMvc.perform(post("/api/auth/demo"))
                .andExpect(status().isOk()));
        String refreshOne = first.path("refreshToken").asText();

        JsonNode second = json(mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshOne))))
                .andExpect(status().isOk()));
        String refreshTwo = second.path("refreshToken").asText();
        assertThat(refreshTwo).isNotEqualTo(refreshOne);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshOne))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshTwo))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("logout revoga a sessão no servidor imediatamente")
    void logoutRevogaSessao() throws Exception {
        JsonNode session = json(mockMvc.perform(post("/api/auth/demo"))
                .andExpect(status().isOk()));
        String access = session.path("token").asText();
        String refresh = session.path("refreshToken").asText();

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refresh))))
                .andExpect(status().isNoContent());

        mockMvc.perform(authorized(get("/api/me"), access))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("refreshToken", refresh))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("access token deixa de autenticar quando a sessão é revogada")
    void revogacaoDeSessaoInvalidaAccessToken() throws Exception {
        JsonNode session = json(mockMvc.perform(post("/api/auth/demo"))
                .andExpect(status().isOk()));
        String access = session.path("token").asText();

        mockMvc.perform(authorized(delete("/api/me/sessions"), access))
                .andExpect(status().isNoContent());

        mockMvc.perform(authorized(get("/api/me"), access))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("sessão expirada não autentica")
    void sessaoExpiradaNaoAutentica() throws Exception {
        JsonNode session = json(mockMvc.perform(post("/api/auth/demo"))
                .andExpect(status().isOk()));
        String access = session.path("token").asText();

        jdbcTemplate.update(
                "update auth_sessions set expires_at = now() - interval '1 second'");

        mockMvc.perform(authorized(get("/api/me"), access))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("resposta 429 informa Retry-After")
    void limiteDeLoginInformaRetryAfter() {
        // coberto em RateLimitIntegrationTest, que usa uma janela curta.
    }
}
