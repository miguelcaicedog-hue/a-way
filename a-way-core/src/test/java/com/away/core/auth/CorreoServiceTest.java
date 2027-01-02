package com.away.core.auth;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class CorreoServiceTest {

    @Test
    void sinConfiguracionNoDespacha() {
        CorreoDespacho despacho = mock(CorreoDespacho.class);
        CorreoService correo = new CorreoService(despacho, "", "", "");
        assertFalse(correo.enviarTokenInvitacion("ana@correo.com", "1234"));
        verify(despacho, never()).enviar(any(SimpleMailMessage.class), any(), any());
    }

    @Test
    void conConfiguracionDespachaSinEsperarSmtp() {
        CorreoDespacho despacho = mock(CorreoDespacho.class);
        CorreoService correo = new CorreoService(despacho, "smtp-user", "smtp-pass", "noreply@away.local");
        assertTrue(correo.enviarClaveTemporal("ana@correo.com", "ana", "Temporal1!"));
        ArgumentCaptor<SimpleMailMessage> mensaje = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(despacho).enviar(mensaje.capture(), eq("la clave temporal"), isNull());
        assertEquals("ana@correo.com", mensaje.getValue().getTo()[0]);
        assertEquals("A-WAY: clave temporal", mensaje.getValue().getSubject());
    }

    @Test
    void dentroDeUnaTransaccionDespachaDespuesDelCommit() {
        CorreoDespacho despacho = mock(CorreoDespacho.class);
        CorreoService correo = new CorreoService(despacho, "smtp-user", "smtp-pass", "");
        TransactionSynchronizationManager.initSynchronization();
        try {
            assertTrue(correo.enviarTokenSuscripcion("ana@correo.com", "Ana", "4321"));
            verify(despacho, never()).enviar(any(SimpleMailMessage.class), any(), any());
            for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                sync.afterCommit();
            }
            verify(despacho).enviar(any(SimpleMailMessage.class), eq("el token de suscripción"), isNull());
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }
}
