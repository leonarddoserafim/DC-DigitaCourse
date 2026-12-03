package com.digitacourse.api.web;

import com.digitacourse.api.service.AccountSecurityService;
import com.digitacourse.api.service.AuthService;
import com.digitacourse.api.web.dto.AuthResponse;
import com.digitacourse.api.web.dto.ForgotPasswordRequest;
import com.digitacourse.api.web.dto.LoginRequest;
import com.digitacourse.api.web.dto.LogoutRequest;
import com.digitacourse.api.web.dto.MessageResponse;
import com.digitacourse.api.web.dto.RefreshRequest;
import com.digitacourse.api.web.dto.ResetPasswordRequest;
import com.digitacourse.api.web.dto.SignupRequest;
import com.digitacourse.api.web.dto.TokenRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Login, cadastro, sessão, confirmação de e-mail e recuperação de senha.")
public class AuthController {

    private final AuthService authService;
    private final AccountSecurityService accountSecurityService;

    public AuthController(
            AuthService authService,
            AccountSecurityService accountSecurityService) {
        this.authService = authService;
        this.accountSecurityService = accountSecurityService;
    }

    @PostMapping("/login")
    @Operation(summary = "Entra com e-mail e senha")
    @ApiResponse(responseCode = "200", description = "Sessão criada")
    @ApiResponse(responseCode = "401", description = "Credenciais inválidas")
    @ApiResponse(responseCode = "429", description = "Muitas tentativas; veja Retry-After")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest http) {
        return authService.login(request, http);
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Cria uma conta e envia a confirmação de e-mail")
    @ApiResponse(responseCode = "201", description = "Conta criada")
    @ApiResponse(responseCode = "409", description = "E-mail já cadastrado")
    public AuthResponse signup(
            @Valid @RequestBody SignupRequest request,
            HttpServletRequest http) {
        return authService.signup(request, http);
    }

    @PostMapping("/demo")
    @Operation(summary = "Entra na conta de demonstração, quando habilitada")
    @ApiResponse(responseCode = "404", description = "Demonstração indisponível neste ambiente")
    public AuthResponse demo(HttpServletRequest http) {
        return authService.demoLogin(http);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotaciona o refresh token e emite um novo access token")
    @ApiResponse(responseCode = "200", description = "Sessão renovada")
    @ApiResponse(responseCode = "401", description = "Refresh token inválido, reutilizado ou revogado")
    public AuthResponse refresh(
            @Valid @RequestBody RefreshRequest request,
            HttpServletRequest http) {
        return authService.refresh(request.refreshToken(), http);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Encerra a sessão no servidor")
    public void logout(@RequestBody(required = false) LogoutRequest request) {
        authService.logout(request == null ? null : request.refreshToken());
    }

    @PostMapping("/verify-email")
    @Operation(summary = "Confirma o e-mail com um token de uso único")
    public MessageResponse verifyEmail(
            @Valid @RequestBody TokenRequest request,
            HttpServletRequest http) {
        return authService.verifyEmail(request.token(), http);
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Solicita recuperação de senha sem revelar se o e-mail existe")
    public MessageResponse forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest http) {
        return authService.forgotPassword(request.email(), http);
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Redefine a senha com um token de uso único")
    @ApiResponse(responseCode = "200", description = "Senha redefinida; sessões revogadas")
    public MessageResponse resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest http) {
        return authService.resetPassword(request.token(), request.password(), http);
    }

    @PostMapping("/confirm-email-change")
    @Operation(summary = "Confirma a alteração de e-mail")
    public MessageResponse confirmEmailChange(
            @Valid @RequestBody TokenRequest request,
            HttpServletRequest http) {
        return accountSecurityService.confirmEmailChange(request.token(), http);
    }

}
