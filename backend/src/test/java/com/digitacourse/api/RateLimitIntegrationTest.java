package com.digitacourse.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digitacourse.api.security.RateLimitService;
import com.digitacourse.api.support.ApiIntegrationTestSupport;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;

@SpringBootTest(properties = {
        "app.security.rate-limit.enabled=true",
        "app.security.rate-limit.window-seconds=60",
        "app.security.rate-limit.login-per-ip=3",
        "app.security.rate-limit.login-per-account=1000",
        "app.security.rate-limit.signup-per-ip=2",
        "app.security.rate-limit.forgot-per-ip=1000",
        "app.security.rate-limit.reset-per-ip=1000",
        "app.security.rate-limit.verify-per-ip=1000",
        "app.security.rate-limit.demo-per-ip=1000",
        "app.security.rate-limit.refresh-per-ip=1000",
        "app.security.rate-limit.login-failure-threshold=1000"
})
class RateLimitIntegrationTest extends ApiIntegrationTestSupport {

    @Autowired
    private RateLimitService rateLimitService;

    @BeforeEach
    void resetWindows() {
        rateLimitService.reset();
    }

    @Test
    @DisplayName("cadastro acima do limite por IP retorna 429 com Retry-After")
    void cadastroAcimaDoLimiteRetorna429() throws Exception {
        for (int index = 1; index <= 2; index++) {
            mockMvc.perform(post("/api/auth/signup")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "name", "Pessoa " + index,
                                    "email", "limite" + index + "@example.com",
                                    "password", "senha-segura"))))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Pessoa 3",
                                "email", "limite3@example.com",
                                "password", "senha-segura"))))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.retryAfterSeconds").isNumber());
    }

    @Test
    @DisplayName("login acima do limite por IP retorna 429 antes de validar credenciais")
    void loginAcimaDoLimiteRetorna429() throws Exception {
        for (int index = 0; index < 3; index++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", DEMO_EMAIL,
                                    "password", "senha-errada"))))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", DEMO_EMAIL,
                                "password", DEMO_PASSWORD))))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    @DisplayName("Requisições GET não entram no limite de autenticação")
    void leiturasNaoConsomemLimite() throws Exception {
        for (int index = 0; index < 5; index++) {
            mockMvc.perform(
                            org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                    .get("/api/catalog"))
                    .andExpect(status().isOk());
        }
        assertThat(rateLimitService.metrics().blocked()).isZero();
    }
}
