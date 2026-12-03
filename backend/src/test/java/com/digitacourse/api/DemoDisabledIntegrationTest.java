package com.digitacourse.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.digitacourse.api.support.ApiIntegrationTestSupport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "app.demo.enabled=false",
        "app.openapi.enabled=false"
})
class DemoDisabledIntegrationTest extends ApiIntegrationTestSupport {

    @Test
    @DisplayName("demo desabilitada responde 404 e não expõe sessão")
    void demoDesabilitadaResponde404() throws Exception {
        mockMvc.perform(post("/api/auth/demo"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(
                        "A demonstração não está disponível neste ambiente."));
    }

    @Test
    @DisplayName("restauração da demo exige conta autenticada e permissão do ambiente")
    void restauracaoDaDemoTambemFicaIndisponivel() throws Exception {
        String token = signup("Joana Teste", "joana@example.com", "senha-segura");

        mockMvc.perform(authorized(post("/api/me/restore-demo"), token))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Swagger e OpenAPI ficam desabilitados quando configurado")
    void documentacaoFicaDesabilitada() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isNotFound());
    }
}
