package com.digitacourse.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digitacourse.api.security.LoginThrottleService;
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
        "app.security.rate-limit.login-per-ip=1000",
        "app.security.rate-limit.login-per-account=1000",
        "app.security.rate-limit.login-failure-threshold=2",
        "app.security.rate-limit.login-failure-window-seconds=60",
        "app.security.rate-limit.login-backoff-seconds=30"
})
class LoginBackoffIntegrationTest extends ApiIntegrationTestSupport {

    @Autowired
    private LoginThrottleService loginThrottleService;

    @Autowired
    private RateLimitService rateLimitService;

    @BeforeEach
    void resetThrottle() {
        loginThrottleService.reset();
        rateLimitService.reset();
    }

    @Test
    @DisplayName("falhas repetidas bloqueiam a conta com backoff mesmo com senha correta")
    void falhasRepetidasBloqueiamConta() throws Exception {
        for (int index = 0; index < 2; index++) {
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
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.retryAfterSeconds").isNumber());
    }

    @Test
    @DisplayName("login bem-sucedido limpa o histórico de falhas da conta")
    void loginComSucessoLimpaFalhas() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", DEMO_EMAIL,
                                "password", "senha-errada"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", DEMO_EMAIL,
                                "password", DEMO_PASSWORD))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", DEMO_EMAIL,
                                "password", "senha-errada"))))
                .andExpect(status().isUnauthorized());

        assertThat(rateLimitService.metrics().blocked()).isZero();
    }
}
