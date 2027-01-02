package com.away.core.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class CorreoService {

    private static final Logger LOG = LoggerFactory.getLogger(CorreoService.class);

    private final CorreoDespacho despacho;
    private final String username;
    private final String password;
    private final String from;

    public CorreoService(CorreoDespacho despacho,
                         @Value("${spring.mail.username:}") String username,
                         @Value("${spring.mail.password:}") String password,
                         @Value("${app.mail.from:}") String from) {
        this.despacho = despacho;
        this.username = username == null ? "" : username.trim();
        this.password = password == null ? "" : password.trim();
        this.from = from == null ? "" : from.trim();
    }

    public boolean puedeEnviar(String destino) {
        return !username.isEmpty() && !password.isEmpty() && destino != null && !destino.trim().isEmpty();
    }

    public boolean enviarClaveTemporal(String destino, String usuario, String claveTemporal) {
        return enviar(destino, "A-WAY: clave temporal",
                "Recibiste una clave temporal para ingresar a A-WAY.\n\n"
                        + "Usuario: " + usuario + "\n"
                        + "Clave temporal: " + claveTemporal + "\n"
                        + "Vence en 30 minutos.\n\n"
                        + "Entra a https://away y cambia la clave al ingresar.",
                "la clave temporal", null);
    }

    public boolean enviarTokenInvitacion(String destino, String token) {
        return enviar(destino, "A-WAY: token de invitación",
                "Recibiste un token de 4 dígitos para activar tu usuario en A-WAY.\n\n"
                        + "Token: " + token + "\n"
                        + "Vence en 48 horas.\n\n"
                        + "Entra a https://away, escribe tu correo y continúa con el token.",
                "el token de invitación", null);
    }

    public boolean enviarTokenSuscripcion(String destino, String nombres, String token) {
        return enviar(destino, "A-WAY: código de suscripción",
                "Recibiste un código de 4 dígitos para confirmar tu suscripción en A-WAY.\n\n"
                        + "Nombre: " + nombres + "\n"
                        + "Código: " + token + "\n"
                        + "Vence en 30 minutos.\n\n"
                        + "Entra a https://away y confirma la suscripción.",
                "el token de suscripción", null);
    }

    public boolean enviarPagoValidado(String destino, String nombres, String nombreLiga, String vigenciaHasta) {
        return enviar(destino, "A-WAY: pago validado",
                "El recibo de la liga " + nombreLiga + " fue validado.\n\n"
                        + "Nombre: " + nombres + "\n"
                        + "Vigencia hasta: " + vigenciaHasta + "\n\n"
                        + "Ya puedes ingresar a https://away.",
                "el aviso de pago validado", null);
    }

    public boolean enviarPagoRechazado(String destino, String nombres, String nombreLiga, String motivo) {
        return enviar(destino, "A-WAY: pago rechazado",
                "El recibo de la liga " + nombreLiga + " fue rechazado.\n\n"
                        + "Nombre: " + nombres + "\n"
                        + "Motivo: " + motivo + "\n\n"
                        + "Entra a https://away y registra un nuevo pago.",
                "el aviso de pago rechazado", null);
    }

    public boolean enviarPagoNuevoMaster(String destino, String nombreLiga, String periodo) {
        return enviar(destino, "A-WAY: pago pendiente de validación",
                "Entró un pago nuevo pendiente de validación.\n\n"
                        + "Liga: " + nombreLiga + "\n"
                        + "Periodo: " + periodo + "\n\n"
                        + "Revisa el recibo en https://away.",
                "el aviso de pago nuevo", null);
    }

    public boolean enviarAvisoVencimientoPrevio(String destino, String nombres, String nombreLiga,
                                                String vigenciaHasta, int diasPrevios) {
        return enviarAvisoVencimientoPrevio(destino, nombres, nombreLiga, vigenciaHasta, diasPrevios, null);
    }

    public boolean enviarAvisoVencimientoPrevio(String destino, String nombres, String nombreLiga,
                                                String vigenciaHasta, int diasPrevios, Runnable alExito) {
        return enviar(destino, "A-WAY: la vigencia vence pronto",
                "La vigencia de la liga " + nombreLiga + " vence en " + diasPrevios + " días.\n\n"
                        + "Nombre: " + nombres + "\n"
                        + "Vigencia hasta: " + vigenciaHasta + "\n\n"
                        + "Entra a https://away y registra el pago para no cortar el acceso.",
                "el recordatorio previo de vencimiento", alExito);
    }

    public boolean enviarAvisoVencimiento(String destino, String nombres, String nombreLiga, String vigenciaHasta) {
        return enviarAvisoVencimiento(destino, nombres, nombreLiga, vigenciaHasta, null);
    }

    public boolean enviarAvisoVencimiento(String destino, String nombres, String nombreLiga, String vigenciaHasta,
                                          Runnable alExito) {
        return enviar(destino, "A-WAY: la vigencia vence hoy",
                "La vigencia de la liga " + nombreLiga + " vence hoy.\n\n"
                        + "Nombre: " + nombres + "\n"
                        + "Vigencia hasta: " + vigenciaHasta + "\n\n"
                        + "Entra a https://away y registra el pago para no cortar el acceso.",
                "el aviso de vencimiento", alExito);
    }

    private boolean enviar(String destino, String asunto, String texto, String descripcion, Runnable alExito) {
        if (username.isEmpty() || password.isEmpty()) {
            LOG.error("No se pudo enviar {}: falta la configuración SMTP", descripcion);
            return false;
        }
        if (destino == null || destino.trim().isEmpty()) {
            LOG.error("No se pudo enviar {}: falta el destinatario", descripcion);
            return false;
        }
        String remitente = from.isEmpty() ? username : from;
        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(destino.trim());
        mensaje.setSubject(asunto);
        mensaje.setText(texto);
        despachar(mensaje, descripcion, alExito);
        return true;
    }

    private void despachar(SimpleMailMessage mensaje, String descripcion, Runnable alExito) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    despacho.enviar(mensaje, descripcion, alExito);
                }
            });
            return;
        }
        despacho.enviar(mensaje, descripcion, alExito);
    }
}
