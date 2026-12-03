package com.digitacourse.api.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "RefreshRequest")
public record RefreshRequest(
        @NotBlank(message = "Informe o refresh token.")
        @Schema(description = "Refresh token recebido no login.")
        String refreshToken) {
}
