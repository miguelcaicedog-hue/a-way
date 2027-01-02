package com.away.core.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class CorreoDespacho {

    private static final Logger LOG = LoggerFactory.getLogger(CorreoDespacho.class);

    private final JavaMailSender mailSender;

    public CorreoDespacho(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async("correoExecutor")
    public void enviar(SimpleMailMessage mensaje, String descripcion, Runnable alExito) {
        try {
            mailSender.send(mensaje);
        } catch (RuntimeException exception) {
            LOG.error("No se pudo enviar {} por SMTP", descripcion);
            return;
        }
        if (alExito != null) {
            alExito.run();
        }
    }
}
