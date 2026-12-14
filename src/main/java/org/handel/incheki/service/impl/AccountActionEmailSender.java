package org.handel.incheki.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.handel.incheki.config.AccountSecurityProperties;
import org.handel.incheki.enums.AccountActionPurpose;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Component
@RequiredArgsConstructor
public class AccountActionEmailSender {
    private final JavaMailSender mailSender;
    private final AccountSecurityProperties properties;

    @Value("${spring.mail.username}")
    private String fromAddress;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void send(AccountActionEmailRequested event) {
        String path = event.purpose() == AccountActionPurpose.EMAIL_VERIFICATION
                ? "/verificar-cuenta"
                : "/restablecer-contrasena";
        String link = UriComponentsBuilder
                .fromUriString(properties.getFrontendBaseUrl())
                .path(path)
                .queryParam("token", event.rawToken())
                .build()
                .toUriString();
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(event.email());
        message.setSubject(event.purpose() == AccountActionPurpose.EMAIL_VERIFICATION
                ? "Verifica tu cuenta de Incheky"
                : "Restablece tu contraseña de Incheky");
        message.setText(event.purpose() == AccountActionPurpose.EMAIL_VERIFICATION
                ? "Hola " + event.name() + ",\n\nVerifica tu cuenta con este enlace:\n"
                    + link + "\n\nEl enlace vence en "
                    + properties.getVerificationTokenHours() + " horas."
                : "Hola " + event.name() + ",\n\nSolicitaste restablecer tu contraseña. Usa este enlace:\n"
                    + link + "\n\nEl enlace vence en "
                    + properties.getPasswordResetTokenMinutes() + " minutos."
                    + "\n\nSi no solicitaste este cambio, ignora este mensaje.");

        try {
            mailSender.send(message);
        } catch (MailException ex) {
            log.error("No se pudo enviar un correo de acción de cuenta; tipo={}", ex.getClass().getName());
        }
    }
}
