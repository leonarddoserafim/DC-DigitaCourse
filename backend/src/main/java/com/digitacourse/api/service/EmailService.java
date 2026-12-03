package com.digitacourse.api.service;

import com.digitacourse.api.domain.UserAccount;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final InMemoryMailbox mailbox;
    private final String mode;
    private final String from;
    private final String appBaseUrl;

    public EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            InMemoryMailbox mailbox,
            @Value("${app.mail.mode:log}") String mode,
            @Value("${app.mail.from:nao-responda@digitacourse.local}") String from,
            @Value("${app.mail.app-base-url:http://localhost:5173}") String appBaseUrl) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailbox = mailbox;
        this.mode = mode == null ? "log" : mode.trim().toLowerCase();
        this.from = from;
        this.appBaseUrl = appBaseUrl.replaceAll("/$", "");
    }

    public void sendVerification(UserAccount user, String token) {
        String link = link("/verificar-email?token=" + token);
        send(
                user.getEmail(),
                "Confirme seu e-mail no DigitaCourse",
                """
                Olá, %s.

                Confirme seu e-mail para concluir a criação da sua conta no DigitaCourse:
                %s

                O link expira em 24 horas e só pode ser usado uma vez.
                Se você não criou esta conta, ignore esta mensagem.
                """.formatted(user.getName(), link));
    }

    public void sendPasswordReset(UserAccount user, String token) {
        String link = link("/redefinir-senha?token=" + token);
        send(
                user.getEmail(),
                "Redefina sua senha do DigitaCourse",
                """
                Olá, %s.

                Recebemos um pedido para redefinir a senha da sua conta:
                %s

                O link expira em 1 hora e só pode ser usado uma vez.
                Se você não pediu a redefinição, ignore esta mensagem.
                """.formatted(user.getName(), link));
    }

    public void sendEmailChange(UserAccount user, String newEmail, String token) {
        String link = link("/confirmar-email?token=" + token);
        send(
                newEmail,
                "Confirme seu novo e-mail no DigitaCourse",
                """
                Olá, %s.

                Recebemos um pedido para usar este endereço na sua conta do DigitaCourse.
                Confirme a alteração neste link:
                %s

                O link expira em 24 horas e só pode ser usado uma vez.
                Se você não pediu a alteração, ignore esta mensagem.
                """.formatted(user.getName(), link));
    }

    public void send(String to, String subject, String body) {
        if ("smtp".equals(mode)) {
            JavaMailSender sender = mailSenderProvider.getIfAvailable();
            if (sender == null) {
                throw new IllegalStateException(
                        "Modo SMTP ativo, mas o Spring Mail não está configurado.");
            }
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            sender.send(message);
            return;
        }

        InMemoryMailbox.MailMessage message = new InMemoryMailbox.MailMessage(
                UUID.randomUUID(), to, subject, body, Instant.now());
        mailbox.add(message);
        log.info("E-mail capturado em modo {} para {}: {}", mode, to, subject);
        log.debug("Conteúdo do e-mail para {}:\n{}", to, body);
    }

    private String link(String path) {
        return appBaseUrl + path;
    }
}
