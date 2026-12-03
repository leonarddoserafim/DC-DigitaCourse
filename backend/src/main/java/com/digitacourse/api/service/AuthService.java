package com.digitacourse.api.service;

import com.digitacourse.api.config.DemoProperties;
import com.digitacourse.api.domain.AuthToken;
import com.digitacourse.api.domain.Notification;
import com.digitacourse.api.domain.UserAccount;
import com.digitacourse.api.domain.UserPreferences;
import com.digitacourse.api.repository.NotificationRepository;
import com.digitacourse.api.repository.UserPreferencesRepository;
import com.digitacourse.api.repository.UserRepository;
import com.digitacourse.api.security.AuthSessionService;
import com.digitacourse.api.security.AuthTokenService;
import com.digitacourse.api.security.ClientIpResolver;
import com.digitacourse.api.security.JwtService;
import com.digitacourse.api.security.LoginThrottleService;
import com.digitacourse.api.web.ApiException;
import com.digitacourse.api.web.dto.AccountExportView;
import com.digitacourse.api.web.dto.AuthResponse;
import com.digitacourse.api.web.dto.ConsentView;
import com.digitacourse.api.web.dto.LoginRequest;
import com.digitacourse.api.web.dto.MessageResponse;
import com.digitacourse.api.web.dto.SignupRequest;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private static final Duration EMAIL_TOKEN_TTL = Duration.ofHours(24);
    private static final Duration RESET_TOKEN_TTL = Duration.ofHours(1);

    private final UserRepository userRepository;
    private final UserPreferencesRepository preferencesRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AccountService accountService;
    private final DemoDataService demoDataService;
    private final AuthSessionService sessionService;
    private final AuthTokenService tokenService;
    private final EmailService emailService;
    private final ConsentService consentService;
    private final AuditService auditService;
    private final LoginThrottleService loginThrottle;
    private final DemoProperties demoProperties;
    private final ClientIpResolver ipResolver;

    public AuthService(
            UserRepository userRepository,
            UserPreferencesRepository preferencesRepository,
            NotificationRepository notificationRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AccountService accountService,
            DemoDataService demoDataService,
            AuthSessionService sessionService,
            AuthTokenService tokenService,
            EmailService emailService,
            ConsentService consentService,
            AuditService auditService,
            LoginThrottleService loginThrottle,
            DemoProperties demoProperties,
            ClientIpResolver ipResolver) {
        this.userRepository = userRepository;
        this.preferencesRepository = preferencesRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.accountService = accountService;
        this.demoDataService = demoDataService;
        this.sessionService = sessionService;
        this.tokenService = tokenService;
        this.emailService = emailService;
        this.consentService = consentService;
        this.auditService = auditService;
        this.loginThrottle = loginThrottle;
        this.demoProperties = demoProperties;
        this.ipResolver = ipResolver;
    }

    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletRequest http) {
        String email = normalize(request.email());
        String ip = ip(http);
        loginThrottle.check(email, ip);
        loginThrottle.checkAccountAttempt(email);

        UserAccount user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        boolean demoBlocked = user != null
                && DemoDataService.DEMO_EMAIL.equalsIgnoreCase(user.getEmail())
                && !demoProperties.isEnabled();

        if (user == null
                || demoBlocked
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            loginThrottle.recordFailure(email, ip);
            throw ApiException.unauthorized("E-mail ou senha incorretos.");
        }

        loginThrottle.recordSuccess(email, ip);
        return session(user, http);
    }

    @Transactional
    public AuthResponse signup(SignupRequest request, HttpServletRequest http) {
        String email = normalize(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("Já existe uma conta com este e-mail. Faça login.");
        }

        UserAccount user = new UserAccount();
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole("Aluno");
        user.setJoinedAt(Instant.now());
        user.setEmailVerified(false);
        userRepository.save(user);

        UserPreferences preferences = new UserPreferences();
        preferences.setUserId(user.getId());
        preferences.setDailyGoalMinutes(10);
        preferences.setPublicProfile(true);
        preferences.setEmailReminders(true);
        preferences.setWeeklySummary(true);
        preferencesRepository.save(preferences);

        Notification welcome = new Notification();
        welcome.setUserId(user.getId());
        welcome.setTitle("Bem-vindo ao DigitaCourse");
        welcome.setMessage("Sua conta está pronta. Confirme seu e-mail e comece pela primeira lição.");
        welcome.setKind("course");
        welcome.setHref("/app/trilhas/fundamentos");
        welcome.setRead(false);
        welcome.setCreatedAt(Instant.now());
        notificationRepository.save(welcome);

        consentService.recordCurrent(user.getId(), ip(http));
        sendVerificationQuietly(user);

        return session(user, http);
    }

    @Transactional
    public AuthResponse demoLogin(HttpServletRequest http) {
        if (!demoProperties.isEnabled()) {
            throw ApiException.notFound("A demonstração não está disponível neste ambiente.");
        }
        UserAccount demo = demoDataService.ensureDemoAccount();
        consentService.recordCurrent(demo.getId(), ip(http));
        return session(demo, http);
    }

    @Transactional
    public AuthResponse restoreDemo(UUID actorId, HttpServletRequest http) {
        if (!demoProperties.isEnabled()) {
            throw ApiException.notFound("A demonstração não está disponível neste ambiente.");
        }
        userRepository.findById(actorId)
                .orElseThrow(() -> ApiException.unauthorized("Sessão expirada. Entre novamente."));
        UserAccount demo = demoDataService.restoreDemoAccount();
        sessionService.revokeForDemoReset(demo.getId());
        consentService.recordCurrent(demo.getId(), ip(http));
        auditService.record(actorId, "DEMO_RESTORED", http, null);
        return session(demo, http);
    }

    public AuthResponse refresh(String refreshToken, HttpServletRequest http) {
        AuthSessionService.IssuedSession issued = sessionService.rotate(
                refreshToken, userAgent(http), ip(http));
        UserAccount user = userRepository.findById(issued.session().getUserId())
                .orElseThrow(() -> ApiException.unauthorized("Sessão expirada. Entre novamente."));
        return response(user, issued);
    }

    @Transactional
    public void logout(String refreshToken) {
        sessionService.logout(refreshToken);
    }

    @Transactional
    public MessageResponse verifyEmail(String token, HttpServletRequest http) {
        AuthToken authToken = tokenService.consume(token, AuthToken.Type.EMAIL_VERIFICATION);
        UserAccount user = requireUser(authToken.getUserId());
        user.setEmailVerified(true);
        userRepository.save(user);
        auditService.record(user.getId(), "EMAIL_VERIFIED", http, null);
        return new MessageResponse("E-mail confirmado com sucesso.");
    }

    @Transactional
    public MessageResponse resendVerification(UUID userId, HttpServletRequest http) {
        UserAccount user = requireUser(userId);
        if (user.isEmailVerified()) {
            throw ApiException.badRequest("Este e-mail já foi confirmado.");
        }
        sendVerificationQuietly(user);
        auditService.record(userId, "EMAIL_VERIFICATION_RESENT", http, null);
        return new MessageResponse("Se o endereço estiver pendente, enviaremos uma nova confirmação.");
    }

    @Transactional
    public MessageResponse forgotPassword(String email, HttpServletRequest http) {
        userRepository.findByEmailIgnoreCase(normalize(email)).ifPresent(user -> {
            if (!DemoDataService.DEMO_EMAIL.equalsIgnoreCase(user.getEmail())) {
                String token = tokenService.issue(
                        user.getId(), AuthToken.Type.PASSWORD_RESET, null, RESET_TOKEN_TTL);
                emailService.sendPasswordReset(user, token);
                auditService.record(user.getId(), "PASSWORD_RESET_REQUESTED", http, null);
            }
        });
        return new MessageResponse(
                "Se existir uma conta com este e-mail, enviaremos as instruções de recuperação.");
    }

    @Transactional
    public MessageResponse resetPassword(String token, String newPassword, HttpServletRequest http) {
        AuthToken authToken = tokenService.consume(token, AuthToken.Type.PASSWORD_RESET);
        UserAccount user = requireUser(authToken.getUserId());
        if (DemoDataService.DEMO_EMAIL.equalsIgnoreCase(user.getEmail())) {
            throw ApiException.badRequest("A conta de demonstração não pode ter a senha alterada.");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        sessionService.revokeAll(user.getId());
        auditService.record(user.getId(), "PASSWORD_RESET_COMPLETED", http, null);
        return new MessageResponse("Senha redefinida. Entre com a nova senha.");
    }

    @Transactional
    public List<ConsentView> consents(UUID userId) {
        return consentService.list(userId);
    }

    @Transactional
    public List<ConsentView> acceptConsents(UUID userId, HttpServletRequest http) {
        requireUser(userId);
        consentService.recordCurrent(userId, ip(http));
        auditService.record(userId, "CONSENT_ACCEPTED", http, null);
        return consentService.list(userId);
    }

    @Transactional
    public AccountExportView export(UUID userId, HttpServletRequest http) {
        UserAccount user = requireUser(userId);
        auditService.record(userId, "DATA_EXPORTED", http, null);
        return new AccountExportView(
                Instant.now(),
                consentService.termsVersion(),
                consentService.privacyVersion(),
                accountService.getAccount(userId),
                consentService.list(userId),
                sessionService.list(userId, null));
    }

    private AuthResponse session(UserAccount user, HttpServletRequest http) {
        AuthSessionService.IssuedSession issued = sessionService.create(
                user, userAgent(http), ip(http));
        return response(user, issued);
    }

    private AuthResponse response(UserAccount user, AuthSessionService.IssuedSession issued) {
        String accessToken = jwtService.createAccessToken(user, issued.session().getId());
        return new AuthResponse(
                accessToken,
                issued.refreshToken(),
                jwtService.accessTokenSeconds(),
                accountService.getAccount(user.getId()));
    }

    private void sendVerificationQuietly(UserAccount user) {
        try {
            String token = tokenService.issue(
                    user.getId(), AuthToken.Type.EMAIL_VERIFICATION, null, EMAIL_TOKEN_TTL);
            emailService.sendVerification(user, token);
        } catch (RuntimeException exception) {
            log.warn("Falha ao enviar confirmação de e-mail para {}: {}",
                    user.getEmail(), exception.getMessage());
        }
    }

    private UserAccount requireUser(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> ApiException.unauthorized("Sessão expirada. Entre novamente."));
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private String ip(HttpServletRequest request) {
        return request == null ? null : ipResolver.resolve(request);
    }

    private String userAgent(HttpServletRequest request) {
        return request == null ? null : request.getHeader("User-Agent");
    }
}
