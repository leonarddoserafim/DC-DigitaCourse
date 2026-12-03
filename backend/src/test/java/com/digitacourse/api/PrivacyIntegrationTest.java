package com.digitacourse.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

class PrivacyIntegrationTest extends ApiIntegrationTestSupport {

    @Test
    @DisplayName("cadastro registra consentimentos versionados de termos e privacidade")
    void cadastroRegistraConsentimentos() throws Exception {
        String token = signup("Fabi Privacidade", "consent@example.com", "senha-segura");

        JsonNode consents = json(mockMvc.perform(
                        authorized(get("/api/me/consents"), token))
                .andExpect(status().isOk()));

        assertThat(consents).hasSize(2);
        assertThat(findByField(consents, "kind", "TERMS")).isNotNull();
        assertThat(findByField(consents, "kind", "PRIVACY")).isNotNull();
        assertThat(findByField(consents, "kind", "TERMS").path("version").asText())
                .isEqualTo("2026.1");

        JsonNode repeated = json(mockMvc.perform(
                        authorized(post("/api/me/consents"), token))
                .andExpect(status().isOk()));
        assertThat(repeated).hasSize(2);
    }

    @Test
    @DisplayName("exportação entrega JSON com conta, consentimentos e sessões")
    void exportacaoEntregaDadosPessoais() throws Exception {
        String email = "exporta@example.com";
        String token = signup("Gabi Exporta", email, "senha-segura");

        String body = mockMvc.perform(authorized(get("/api/me/export"), token))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Content-Disposition",
                        "attachment; filename=\"digitacourse-dados.json\""))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode export = objectMapper.readTree(body);
        assertThat(export.path("account").path("user").path("email").asText())
                .isEqualTo(email);
        assertThat(export.path("consents")).hasSize(2);
        assertThat(export.path("sessions")).isNotEmpty();
        assertThat(export.path("termsVersion").asText()).isEqualTo("2026.1");
        assertThat(export.path("privacyVersion").asText()).isEqualTo("2026.1");
        assertThat(export.path("exportedAt").asText()).isNotBlank();

        Integer audits = jdbcTemplate.queryForObject(
                "select count(*) from audit_log where action = 'DATA_EXPORTED'", Integer.class);
        assertThat(audits).isEqualTo(1);
    }

    @Test
    @DisplayName("troca de senha exige senha atual e revoga todas as sessões")
    void trocaDeSenhaRevogaSessoes() throws Exception {
        String email = "senha@example.com";
        String token = signup("Hugo Senha", email, "senha-antiga");

        mockMvc.perform(authorized(post("/api/me/password"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "senha-errada",
                                "newPassword", "senha-nova"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(authorized(post("/api/me/password"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", "senha-antiga",
                                "newPassword", "senha-nova"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(authorized(get("/api/me"), token))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "senha-antiga"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "senha-nova"))))
                .andExpect(status().isOk());

        Integer audits = jdbcTemplate.queryForObject(
                "select count(*) from audit_log where action = 'PASSWORD_CHANGED'", Integer.class);
        assertThat(audits).isEqualTo(1);
    }

    @Test
    @DisplayName("exclusão exige confirmação EXCLUIR e apaga a conta e os dados")
    void exclusaoExigeConfirmacaoForte() throws Exception {
        String email = "excluir@example.com";
        String token = signup("Iara Excluir", email, "senha-segura");

        mockMvc.perform(authorized(delete("/api/me"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "password", "senha-segura",
                                "confirmation", "APAGAR"))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(authorized(delete("/api/me"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "password", "senha-segura",
                                "confirmation", "EXCLUIR"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(authorized(get("/api/me"), token))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", "senha-segura"))))
                .andExpect(status().isUnauthorized());

        Integer users = jdbcTemplate.queryForObject(
                "select count(*) from users where email = ?", Integer.class, email);
        assertThat(users).isZero();
    }

    @Test
    @DisplayName("conta de demonstração não permite alterar senha nem excluir")
    void demoNaoPermiteAlteracoesDestrutivas() throws Exception {
        String token = demoToken();

        mockMvc.perform(authorized(post("/api/me/password"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", DEMO_PASSWORD,
                                "newPassword", "outra-senha"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "A conta de demonstração é compartilhada e não pode ser alterada desta forma."));

        mockMvc.perform(authorized(delete("/api/me"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "password", DEMO_PASSWORD,
                                "confirmation", "EXCLUIR"))))
                .andExpect(status().isConflict());
    }
}
