package com.digitacourse.api.web;

import com.digitacourse.api.security.AuthSessionService;
import com.digitacourse.api.security.AuthenticatedUser;
import com.digitacourse.api.service.AccountSecurityService;
import com.digitacourse.api.service.AccountService;
import com.digitacourse.api.service.AuditService;
import com.digitacourse.api.service.AuthService;
import com.digitacourse.api.web.dto.AccountExportView;
import com.digitacourse.api.web.dto.AccountView;
import com.digitacourse.api.web.dto.AuthResponse;
import com.digitacourse.api.web.dto.ConsentView;
import com.digitacourse.api.web.dto.DeleteAccountRequest;
import com.digitacourse.api.web.dto.EmailChangeRequest;
import com.digitacourse.api.web.dto.MessageResponse;
import com.digitacourse.api.web.dto.PasswordChangeRequest;
import com.digitacourse.api.web.dto.ProfileUpdateRequest;
import com.digitacourse.api.web.dto.SessionView;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
@Tag(name = "Conta", description = "Perfil, sessões, segurança, privacidade e dados do aluno.")
@SecurityRequirement(name = "bearerAuth")
public class MeController {

    private final AccountService accountService;
    private final AccountSecurityService accountSecurityService;
    private final AuthService authService;
    private final AuthSessionService sessionService;
    private final AuditService auditService;

    public MeController(
            AccountService accountService,
            AccountSecurityService accountSecurityService,
            AuthService authService,
            AuthSessionService sessionService,
            AuditService auditService) {
        this.accountService = accountService;
        this.accountSecurityService = accountSecurityService;
        this.authService = authService;
        this.sessionService = sessionService;
        this.auditService = auditService;
    }

    @GetMapping
    @Operation(summary = "Retorna o estado completo da conta")
    public AccountView me(@AuthenticationPrincipal AuthenticatedUser user) {
        return accountService.getAccount(user.id());
    }

    @PatchMapping
    @Operation(summary = "Atualiza nome, meta e preferências")
    public AccountView updateProfile(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestBody ProfileUpdateRequest request) {
        return accountService.updateProfile(user.id(), request);
    }

    @PostMapping("/reset-progress")
    @Operation(summary = "Apaga tentativas e lições concluídas")
    public AccountView resetProgress(@AuthenticationPrincipal AuthenticatedUser user) {
        return accountService.resetProgress(user.id());
    }

    @GetMapping("/sessions")
    @Operation(summary = "Lista as sessões ativas")
    public List<SessionView> sessions(@AuthenticationPrincipal AuthenticatedUser user) {
        return sessionService.list(user.id(), user.sessionId());
    }

    @DeleteMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Revoga uma sessão específica")
    public void revokeSession(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID sessionId,
            HttpServletRequest http) {
        sessionService.revokeSession(user.id(), sessionId);
        auditService.record(user.id(), "SESSION_REVOKED", http, sessionId.toString());
    }

    @DeleteMapping("/sessions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Revoga todas as sessões, incluindo a atual")
    public void revokeAllSessions(
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest http) {
        sessionService.revokeAll(user.id());
        auditService.record(user.id(), "SESSIONS_REVOKED", http, null);
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Troca a senha com confirmação da senha atual")
    public void changePassword(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody PasswordChangeRequest request,
            HttpServletRequest http) {
        accountSecurityService.changePassword(user.id(), request, http);
    }

    @PatchMapping("/email")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Solicita a alteração de e-mail com confirmação no novo endereço")
    public MessageResponse requestEmailChange(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody EmailChangeRequest request,
            HttpServletRequest http) {
        return accountSecurityService.requestEmailChange(user.id(), request, http);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Exclui a conta com confirmação forte")
    public void deleteAccount(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody DeleteAccountRequest request,
            HttpServletRequest http) {
        accountSecurityService.deleteAccount(user.id(), request, http);
    }

    @GetMapping("/export")
    @Operation(summary = "Exporta os dados pessoais do próprio aluno em JSON")
    public ResponseEntity<AccountExportView> export(
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest http) {
        AccountExportView data = authService.export(user.id(), http);
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"digitacourse-dados.json\"")
                .contentType(MediaType.APPLICATION_JSON)
                .body(data);
    }

    @GetMapping("/consents")
    @Operation(summary = "Lista os consentimentos registrados")
    public List<ConsentView> consents(@AuthenticationPrincipal AuthenticatedUser user) {
        return authService.consents(user.id());
    }

    @PostMapping("/consents")
    @Operation(summary = "Registra o aceite das versões atuais dos termos e da privacidade")
    public List<ConsentView> acceptConsents(
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest http) {
        return authService.acceptConsents(user.id(), http);
    }

    @PostMapping("/verify-email/resend")
    @Operation(summary = "Reenvia a confirmação de e-mail")
    public MessageResponse resendVerification(
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest http) {
        return authService.resendVerification(user.id(), http);
    }

    @PostMapping("/restore-demo")
    @Operation(summary = "Restaura e entra na conta de demonstração, quando habilitada")
    public AuthResponse restoreDemo(
            @AuthenticationPrincipal AuthenticatedUser user,
            HttpServletRequest http) {
        return authService.restoreDemo(user.id(), http);
    }
}
