package com.digitacourse.api;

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
        "app.security.rate-limit.login-per-account=2",
        "app.security.rate-limit.login-failure-threshold=1000"
})
class AccountRateLimitIntegrationTest extends ApiIntegrationTestSupport {

    @Autowired
    private RateLimitService rateLimitService;

    @Autowired
    private LoginThrottleService loginThrottleService;

    @BeforeEach
    void resetWindows() {
        rateLimitService.reset();
        loginThrottleService.reset();
    }

    @Test
    @DisplayName("limite por conta bloqueia mesmo com IP e credenciais válidas")
    void limitePorContaBloqueia() throws Exception {
        for (int index = 0; index < 2; index++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "email", DEMO_EMAIL,
                                    "password", DEMO_PASSWORD))))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", DEMO_EMAIL,
                                "password", DEMO_PASSWORD))))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.message").value(
                        "Muitas tentativas de login para esta conta. Aguarde antes de tentar novamente."))
                .andExpect(jsonPath("$.retryAfterSeconds").isNumber());
    }
}
