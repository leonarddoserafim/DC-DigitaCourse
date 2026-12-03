package com.digitacourse.api.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "TokenRequest")
public record TokenRequest(
        @NotBlank(message = "Informe o token.")
        @Schema(description = "Token de uso único enviado por e-mail.")
        String token) {
}
