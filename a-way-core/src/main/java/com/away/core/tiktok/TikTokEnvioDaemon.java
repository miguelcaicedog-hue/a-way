package com.away.core.tiktok;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TikTokEnvioDaemon {

    private static final Logger log = LoggerFactory.getLogger(TikTokEnvioDaemon.class);

    private final TikTokEnvioAutoService envioAuto;

    public TikTokEnvioDaemon(TikTokEnvioAutoService envioAuto) {
        this.envioAuto = envioAuto;
    }

    @Scheduled(fixedDelayString = "#{@tikTokProperties.envioAutoIntervalSeconds * 1000}")
    public void tick() {
        try {
            envioAuto.procesarCorriendo();
        } catch (Exception ex) {
            log.warn("Demonio TikTok envío automático: {}", ex.getMessage());
        }
    }
}
