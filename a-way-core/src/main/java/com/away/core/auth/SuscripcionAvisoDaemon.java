package com.away.core.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SuscripcionAvisoDaemon {

    private static final Logger LOG = LoggerFactory.getLogger(SuscripcionAvisoDaemon.class);

    private final SuscripcionService suscripciones;

    public SuscripcionAvisoDaemon(SuscripcionService suscripciones) {
        this.suscripciones = suscripciones;
    }

    @Scheduled(cron = "0 0 8 * * *", zone = "America/Guayaquil")
    public void tick() {
        try {
            suscripciones.avisarVencimientos();
        } catch (Exception ex) {
            LOG.warn("Avisos de vencimiento de suscripción: {}", ex.getMessage());
        }
    }
}
