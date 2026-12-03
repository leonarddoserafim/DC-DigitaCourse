package com.digitacourse.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final Set<String> PUBLIC_WITHOUT_401 = Set.of(
            "/api/auth/signup",
            "/api/auth/demo",
            "/api/auth/logout",
            "/api/auth/verify-email",
            "/api/auth/forgot-password",
            "/api/auth/reset-password",
            "/api/auth/confirm-email-change",
            "/api/catalog",
            "/api/health",
            "/api/dev/mailbox");

    private static final Set<String> RATE_LIMITED_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/signup",
            "/api/auth/forgot-password",
            "/api/auth/reset-password",
            "/api/auth/verify-email",
            "/api/auth/demo",
            "/api/auth/refresh",
            "/api/me/verify-email/resend",
            "/api/me/restore-demo");

    @Bean
    public OpenAPI digitacourseOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("DigitaCourse API")
                        .version("0.3.0")
                        .description("""
                                API REST do DigitaCourse: catálogo, autenticação, progresso,
                                privacidade e dados do aluno.

                                Autenticação: envie o access token no cabeçalho
                                `Authorization: Bearer <token>`. O access token é curto;
                                renove com `POST /api/auth/refresh` e o refresh token rotativo.
                                """)
                        .contact(new Contact()
                                .name("DigitaCourse")
                                .email("contato@digitacourse.com")))
                .servers(List.of(new Server().url("/").description("Ambiente atual")))
                .components(new Components()
                        .addSecuritySchemes(
                                "bearerAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Access token JWT emitido por /api/auth/login.")));
    }

    @Bean
    public OpenApiCustomizer errorResponsesCustomizer() {
        return openApi -> {
            Paths paths = openApi.getPaths();
            if (paths == null) {
                return;
            }
            paths.forEach((path, item) -> addErrors(path, item));
        };
    }

    private void addErrors(String path, PathItem item) {
        item.readOperations().forEach(operation -> {
            add(operation, "400", "Requisição inválida ou validação reprovada", 400,
                    "Informe um e-mail válido.");
            if (!PUBLIC_WITHOUT_401.contains(path)) {
                add(operation, "401", "Sessão ausente, expirada ou revogada", 401,
                        "Sessão expirada. Entre novamente.");
            }
            if (RATE_LIMITED_PATHS.contains(path)) {
                add(operation, "429", "Limite de tentativas excedido", 429,
                        "Muitas solicitações. Aguarde antes de tentar novamente.");
            }
        });
    }

    private void add(
            Operation operation, String code, String description, int status, String example) {
        if (operation.getResponses() != null && operation.getResponses().get(code) != null) {
            return;
        }
        ObjectSchema schema = new ObjectSchema();
        schema.addProperty("status", new IntegerSchema().example(status));
        schema.addProperty("message", new StringSchema().example(example));
        Content content = new Content()
                .addMediaType("application/json", new MediaType().schema(schema));
        ApiResponse response = new ApiResponse()
                .description(description)
                .content(content);
        operation.getResponses().addApiResponse(code, response);
    }
}
