package com.digitacourse.api.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "LogoutRequest")
public record LogoutRequest(String refreshToken) {
}
