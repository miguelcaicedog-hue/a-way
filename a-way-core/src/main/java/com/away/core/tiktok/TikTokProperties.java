package com.away.core.tiktok;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.tiktok")
public class TikTokProperties {

    private String clientKey = "";
    private String clientSecret = "";
    private String redirectUri = "";
    private String scopes = "user.info.basic,video.upload";
    private String successRedirect = "https://away/";
    private String ffmpegPath = "ffmpeg";
    private int watermarkMargin = 24;
    private double watermarkHeightPct = 0.12;
    private int maxPendingDrafts = 5;

    public String getClientKey() {
        return clientKey;
    }

    public void setClientKey(String clientKey) {
        this.clientKey = clientKey;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    public String getRedirectUri() {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri) {
        this.redirectUri = redirectUri;
    }

    public String getScopes() {
        return scopes;
    }

    public void setScopes(String scopes) {
        this.scopes = scopes;
    }

    public String getSuccessRedirect() {
        return successRedirect;
    }

    public void setSuccessRedirect(String successRedirect) {
        this.successRedirect = successRedirect;
    }

    public String getFfmpegPath() {
        return ffmpegPath;
    }

    public void setFfmpegPath(String ffmpegPath) {
        this.ffmpegPath = ffmpegPath;
    }

    public int getWatermarkMargin() {
        return watermarkMargin;
    }

    public void setWatermarkMargin(int watermarkMargin) {
        this.watermarkMargin = watermarkMargin;
    }

    public double getWatermarkHeightPct() {
        return watermarkHeightPct;
    }

    public void setWatermarkHeightPct(double watermarkHeightPct) {
        this.watermarkHeightPct = watermarkHeightPct;
    }

    public int getMaxPendingDrafts() {
        return maxPendingDrafts;
    }

    public void setMaxPendingDrafts(int maxPendingDrafts) {
        this.maxPendingDrafts = maxPendingDrafts;
    }
}
