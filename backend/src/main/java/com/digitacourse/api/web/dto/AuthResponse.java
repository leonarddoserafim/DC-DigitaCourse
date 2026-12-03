package com.digitacourse.api.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "AuthResponse", description = "Sessão emitida pela API e estado completo da conta.")
public record AuthResponse(
        @Schema(description = "Access token JWT de vida curta.", example = "eyJhbGciOiJIUzI1NiJ9...")
        String token,
        @Schema(description = "Refresh token opaco e rotativo. Guarde-o para renovar a sessão.")
        String refreshToken,
        @Schema(description = "Validade do access token em segundos.", example = "900")
        long expiresIn,
        AccountView account) {
}
