package com.digitacourse.api.service;

import com.digitacourse.api.domain.AuthToken;
import com.digitacourse.api.domain.UserAccount;
import com.digitacourse.api.repository.UserRepository;
import com.digitacourse.api.security.AuthSessionService;
import com.digitacourse.api.security.AuthTokenService;
import com.digitacourse.api.security.ClientIpResolver;
import com.digitacourse.api.web.ApiException;
import com.digitacourse.api.web.dto.DeleteAccountRequest;
import com.digitacourse.api.web.dto.EmailChangeRequest;
import com.digitacourse.api.web.dto.MessageResponse;
import com.digitacourse.api.web.dto.PasswordChangeRequest;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountSecurityService {

    private static final Duration EMAIL_CHANGE_TTL = Duration.ofHours(24);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthTokenService tokenService;
    private final AuthSessionService sessionService;
    private final EmailService emailService;
    private final AuditService auditService;
    private final ClientIpResolver ipResolver;

    public AccountSecurityService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthTokenService tokenService,
            AuthSessionService sessionService,
            EmailService emailService,
            AuditService auditService,
            ClientIpResolver ipResolver) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.sessionService = sessionService;
        this.emailService = emailService;
        this.auditService = auditService;
        this.ipResolver = ipResolver;
    }

    @Transactional
    public void changePassword(
            UUID userId, PasswordChangeRequest request, HttpServletRequest http) {
        UserAccount user = requireUser(userId);
        blockDemo(user);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("A senha atual não confere.");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw ApiException.badRequest("A nova senha precisa ser diferente da atual.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        sessionService.revokeAll(user.getId());
        auditService.record(user.getId(), "PASSWORD_CHANGED", http, null);
    }

    @Transactional
    public MessageResponse requestEmailChange(
            UUID userId, EmailChangeRequest request, HttpServletRequest http) {
        UserAccount user = requireUser(userId);
        blockDemo(user);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.badRequest("A senha atual não confere.");
        }

        String newEmail = request.newEmail().trim().toLowerCase(Locale.ROOT);
        if (newEmail.equalsIgnoreCase(user.getEmail())) {
            throw ApiException.badRequest("O novo e-mail precisa ser diferente do atual.");
        }
        if (userRepository.existsByEmailIgnoreCase(newEmail)) {
            throw ApiException.conflict("Já existe uma conta com este e-mail.");
        }

        user.setPendingEmail(newEmail);
        userRepository.save(user);

        String token = tokenService.issue(
                user.getId(), AuthToken.Type.EMAIL_CHANGE, newEmail, EMAIL_CHANGE_TTL);
        emailService.sendEmailChange(user, newEmail, token);
        auditService.record(user.getId(), "EMAIL_CHANGE_REQUESTED", http, "novo e-mail solicitado");
        return new MessageResponse(
                "Enviamos uma confirmação para o novo endereço. O e-mail atual continua ativo até a confirmação.");
    }

    @Transactional
    public MessageResponse confirmEmailChange(String token, HttpServletRequest http) {
        AuthToken authToken = tokenService.consume(token, AuthToken.Type.EMAIL_CHANGE);
        UserAccount user = requireUser(authToken.getUserId());
        String target = authToken.getTargetEmail();
        if (target == null || target.isBlank()) {
            throw ApiException.badRequest("Token inválido ou expirado.");
        }
        if (!target.equalsIgnoreCase(user.getPendingEmail())) {
            throw ApiException.badRequest("Este pedido de alteração não está mais ativo.");
        }
        userRepository.findByEmailIgnoreCase(target).ifPresent(existing -> {
            if (!existing.getId().equals(user.getId())) {
                throw ApiException.conflict("Já existe uma conta com este e-mail.");
            }
        });

        user.setEmail(target);
        user.setPendingEmail(null);
        user.setEmailVerified(true);
        userRepository.save(user);
        sessionService.revokeAll(user.getId());
        auditService.record(user.getId(), "EMAIL_CHANGED", http, "e-mail confirmado");
        return new MessageResponse("E-mail alterado. Entre novamente com o novo endereço.");
    }

    @Transactional
    public void deleteAccount(
            UUID userId, DeleteAccountRequest request, HttpServletRequest http) {
        UserAccount user = requireUser(userId);
        blockDemo(user);
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw ApiException.badRequest("A senha atual não confere.");
        }
        if (!"EXCLUIR".equals(request.confirmation().trim().toUpperCase(Locale.ROOT))) {
            throw ApiException.badRequest("Digite EXCLUIR para confirmar a exclusão definitiva.");
        }

        auditService.record(user.getId(), "ACCOUNT_DELETED", http, "exclusão definitiva");
        userRepository.delete(user);
    }

    private UserAccount requireUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Sessão expirada. Entre novamente."));
    }

    private void blockDemo(UserAccount user) {
        if (DemoDataService.DEMO_EMAIL.equalsIgnoreCase(user.getEmail())) {
            throw ApiException.conflict(
                    "A conta de demonstração é compartilhada e não pode ser alterada desta forma.");
        }
    }

    public String ip(HttpServletRequest request) {
        return request == null ? null : ipResolver.resolve(request);
    }
}
