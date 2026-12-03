package com.digitacourse.api.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "DeleteAccountRequest")
public record DeleteAccountRequest(
        @NotBlank(message = "Confirme sua senha.")
        String password,

        @NotBlank(message = "Digite EXCLUIR para confirmar.")
        @Schema(description = "Confirmação literal: EXCLUIR.", example = "EXCLUIR")
        String confirmation) {
}
