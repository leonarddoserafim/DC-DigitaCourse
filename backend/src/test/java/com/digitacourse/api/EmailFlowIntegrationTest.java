package com.digitacourse.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digitacourse.api.service.InMemoryMailbox;
import com.digitacourse.api.support.ApiIntegrationTestSupport;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

class EmailFlowIntegrationTest extends ApiIntegrationTestSupport {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("token=([A-Za-z0-9_-]+)");

    @Autowired
    private InMemoryMailbox mailbox;

    @BeforeEach
    void clearMailbox() {
        mailbox.clear();
    }

    @Test
    @DisplayName("cadastro envia confirmação de e-mail de uso único")
    void cadastroEnviaConfirmacao() throws Exception {
        String email = "verifica@example.com";
        String token = signup("Ana Verifica", email, "senha-segura");

        InMemoryMailbox.MailMessage message = mailbox.latestTo(email);
        assertThat(message).isNotNull();
        assertThat(message.subject()).contains("Confirme seu e-mail");

        String verificationToken = extractToken(message);
        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("token", verificationToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("E-mail confirmado com sucesso."));

        assertThat(me(token).path("user").path("emailVerified").asBoolean()).isTrue();

        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("token", verificationToken))))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("reenvio de confirmação exige autenticação e gera novo token")
    void reenvioDeConfirmacaoGeraNovoToken() throws Exception {
        String email = "reenvio@example.com";
        String token = signup("Bia Reenvio", email, "senha-segura");
        String firstToken = extractToken(mailbox.latestTo(email));

        mailbox.clear();
        mockMvc.perform(authorized(post("/api/me/verify-email/resend"), token))
                .andExpect(status().isOk());

        InMemoryMailbox.MailMessage resent = mailbox.latestTo(email);
        assertThat(resent).isNotNull();
        assertThat(extractToken(resent)).isNotEqualTo(firstToken);
    }

    @Test
    @DisplayName("recuperação de senha não revela se o e-mail existe")
    void recuperacaoNaoRevelaExistencia() throws Exception {
        signup("Caio Existe", "existe@example.com", "senha-segura");
        mailbox.clear();

        String respostaExistente = json(mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("email", "existe@example.com"))))
                .andExpect(status().isAccepted()))
                .path("message").asText();

        mailbox.clear();
        String respostaInexistente = json(mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("email", "nao-existe@example.com"))))
                .andExpect(status().isAccepted()))
                .path("message").asText();

        assertThat(respostaInexistente).isEqualTo(respostaExistente);
        assertThat(mailbox.latestTo("nao-existe@example.com")).isNull();
    }

    @Test
    @DisplayName("redefinição de senha consome o token e revoga sessões")
    void redefinicaoDeSenhaRevogaSessoes() throws Exception {
        String email = "reset@example.com";
        String oldPassword = "senha-antiga";
        String newPassword = "senha-nova";
        String token = signup("Duda Reset", email, oldPassword);

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email))))
                .andExpect(status().isAccepted());

        String resetToken = extractToken(mailbox.latestTo(email));
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", resetToken,
                                "password", newPassword))))
                .andExpect(status().isOk());

        mockMvc.perform(authorized(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                .get("/api/me"),
                        token))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "token", resetToken,
                                "password", newPassword))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", oldPassword))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email,
                                "password", newPassword))))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("alteração de e-mail só vale após confirmação no novo endereço")
    void alteracaoDeEmailExigeConfirmacao() throws Exception {
        String oldEmail = "antigo@example.com";
        String newEmail = "novo@example.com";
        String token = signup("Eva Email", oldEmail, "senha-segura");

        mockMvc.perform(authorized(patch("/api/me/email"), token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "newEmail", newEmail,
                                "password", "senha-segura"))))
                .andExpect(status().isAccepted());

        assertThat(me(token).path("user").path("email").asText()).isEqualTo(oldEmail);
        assertThat(me(token).path("user").path("pendingEmail").asText()).isEqualTo(newEmail);

        InMemoryMailbox.MailMessage message = mailbox.latestTo(newEmail);
        assertThat(message).isNotNull();

        mockMvc.perform(post("/api/auth/confirm-email-change")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("token", extractToken(message)))))
                .andExpect(status().isOk());

        mockMvc.perform(authorized(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                .get("/api/me"),
                        token))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", oldEmail,
                                "password", "senha-segura"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", newEmail,
                                "password", "senha-segura"))))
                .andExpect(status().isOk());
    }

    private String extractToken(InMemoryMailbox.MailMessage message) {
        assertThat(message).as("mensagem de e-mail").isNotNull();
        Matcher matcher = TOKEN_PATTERN.matcher(message.body());
        assertThat(matcher.find()).as("token no corpo do e-mail").isTrue();
        return matcher.group(1);
    }
}
