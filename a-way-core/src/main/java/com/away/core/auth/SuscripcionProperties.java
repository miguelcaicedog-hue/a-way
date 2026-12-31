package com.away.core.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.suscripcion")
public class SuscripcionProperties {

    private int avisoDiasPrevios = 7;

    public int getAvisoDiasPrevios() {
        return avisoDiasPrevios;
    }

    public void setAvisoDiasPrevios(int avisoDiasPrevios) {
        this.avisoDiasPrevios = avisoDiasPrevios;
    }
}
