package com.digitacourse.api.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

@Schema(name = "AccountExportView", description = "Exportação dos dados pessoais do próprio aluno.")
public record AccountExportView(
        Instant exportedAt,
        String termsVersion,
        String privacyVersion,
        AccountView account,
        List<ConsentView> consents,
        List<SessionView> sessions) {
}
