package com.digitacourse.api.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "PasswordChangeRequest")
public record PasswordChangeRequest(
        @NotBlank(message = "Informe sua senha atual.")
        String currentPassword,

        @NotBlank(message = "Crie uma nova senha.")
        @Size(min = 6, max = 72, message = "A nova senha precisa ter pelo menos 6 caracteres.")
        String newPassword) {
}
