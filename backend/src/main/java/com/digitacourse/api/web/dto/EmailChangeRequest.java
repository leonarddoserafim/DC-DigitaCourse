package com.digitacourse.api.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "EmailChangeRequest")
public record EmailChangeRequest(
        @NotBlank(message = "Informe o novo e-mail.")
        @Email(message = "Informe um e-mail válido.")
        String newEmail,

        @NotBlank(message = "Confirme sua senha atual.")
        String password) {
}
