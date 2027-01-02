package com.away.core.auth;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CorreoDespachoTest {

    @Test
    void enviaYAvisaElExito() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        CorreoDespacho despacho = new CorreoDespacho(mailSender);
        AtomicBoolean marcado = new AtomicBoolean(false);
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setTo("ana@correo.com");
        despacho.enviar(mensaje, "el token", () -> marcado.set(true));
        verify(mailSender).send(mensaje);
        assertTrue(marcado.get());
    }

    @Test
    void siSmtpFallaNoMarcaElExito() {
        JavaMailSender mailSender = mock(JavaMailSender.class);
        doThrow(new RuntimeException("smtp")).when(mailSender).send(any(SimpleMailMessage.class));
        CorreoDespacho despacho = new CorreoDespacho(mailSender);
        AtomicBoolean marcado = new AtomicBoolean(false);
        despacho.enviar(new SimpleMailMessage(), "el token", () -> marcado.set(true));
        assertFalse(marcado.get());
    }
}
