package com.digitacourse.api.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "ResetPasswordRequest")
public record ResetPasswordRequest(
        @NotBlank(message = "Informe o token.")
        String token,

        @NotBlank(message = "Crie uma senha.")
        @Size(min = 6, max = 72, message = "A senha precisa ter pelo menos 6 caracteres.")
        String password) {
}
