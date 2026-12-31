package com.away.core.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class CorreoService {

    private static final Logger LOG = LoggerFactory.getLogger(CorreoService.class);

    private final JavaMailSender mailSender;
    private final String username;
    private final String password;
    private final String from;

    public CorreoService(JavaMailSender mailSender,
                         @Value("${spring.mail.username:}") String username,
                         @Value("${spring.mail.password:}") String password,
                         @Value("${app.mail.from:}") String from) {
        this.mailSender = mailSender;
        this.username = username == null ? "" : username.trim();
        this.password = password == null ? "" : password.trim();
        this.from = from == null ? "" : from.trim();
    }

    public boolean enviarClaveTemporal(String destino, String usuario, String claveTemporal) {
        if (username.isEmpty() || password.isEmpty()) {
            LOG.error("No se pudo enviar la clave temporal: falta la configuración SMTP");
            return false;
        }
        String remitente = from.isEmpty() ? username : from;
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(destino);
            mensaje.setSubject("A-WAY: clave temporal");
            mensaje.setText("Recibiste una clave temporal para ingresar a A-WAY.\n\n"
                    + "Usuario: " + usuario + "\n"
                    + "Clave temporal: " + claveTemporal + "\n"
                    + "Vence en 30 minutos.\n\n"
                    + "Entra a https://away y cambia la clave al ingresar.");
            mailSender.send(mensaje);
            return true;
        } catch (RuntimeException exception) {
            LOG.error("No se pudo enviar la clave temporal por SMTP");
            return false;
        }
    }

    public boolean enviarTokenSuscripcion(String destino, String nombres, String token) {
        if (username.isEmpty() || password.isEmpty()) {
            LOG.error("No se pudo enviar el token de suscripción: falta la configuración SMTP");
            return false;
        }
        String remitente = from.isEmpty() ? username : from;
        try {
            SimpleMailMessage mensaje = new SimpleMailMessage();
            mensaje.setFrom(remitente);
            mensaje.setTo(destino);
            mensaje.setSubject("A-WAY: código de suscripción");
            mensaje.setText("Recibiste un código de 4 dígitos para confirmar tu suscripción en A-WAY.\n\n"
                    + "Nombre: " + nombres + "\n"
                    + "Código: " + token + "\n"
                    + "Vence en 30 minutos.\n\n"
                    + "Entra a https://away y confirma la suscripción.");
            mailSender.send(mensaje);
            return true;
        } catch (RuntimeException exception) {
            LOG.error("No se pudo enviar el token de suscripción por SMTP");
            return false;
        }
    }
}
