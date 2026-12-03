package com.digitacourse.api.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;

@Schema(name = "ConsentView", description = "Consentimento registrado para uma versão dos termos.")
public record ConsentView(UUID id, String kind, String version, Instant acceptedAt) {
}
