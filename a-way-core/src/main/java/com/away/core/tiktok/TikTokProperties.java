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
    /** docker-exec (default) o local (binario FFMPEG_PATH). */
    private String ffmpegMode = "docker-exec";
    private String ffmpegContainer = "away-ffmpeg";
    private String dockerPath = "docker";
    /** Directorio de trabajo visible para Java. Vacío = APP_SECRETOS_DIR/tiktok-work. */
    private String workDir = "";
    /** Mismo árbol dentro del contenedor away-ffmpeg. */
    private String containerWorkDir = "/away-data/tiktok-work";
    private String ffmpegPath = "ffmpeg";
    private int watermarkMargin = 14;
    private double watermarkHeightPct = 0.24;
    private int maxPendingDrafts = 5;
    private int envioAutoIntervalSeconds = 20;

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

    public String getFfmpegMode() {
        return ffmpegMode;
    }

    public void setFfmpegMode(String ffmpegMode) {
        this.ffmpegMode = ffmpegMode;
    }

    public String getFfmpegContainer() {
        return ffmpegContainer;
    }

    public void setFfmpegContainer(String ffmpegContainer) {
        this.ffmpegContainer = ffmpegContainer;
    }

    public String getDockerPath() {
        return dockerPath;
    }

    public void setDockerPath(String dockerPath) {
        this.dockerPath = dockerPath;
    }

    public String getWorkDir() {
        return workDir;
    }

    public void setWorkDir(String workDir) {
        this.workDir = workDir;
    }

    public String getContainerWorkDir() {
        return containerWorkDir;
    }

    public void setContainerWorkDir(String containerWorkDir) {
        this.containerWorkDir = containerWorkDir;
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

    public int getEnvioAutoIntervalSeconds() {
        return envioAutoIntervalSeconds;
    }

    public void setEnvioAutoIntervalSeconds(int envioAutoIntervalSeconds) {
        this.envioAutoIntervalSeconds = envioAutoIntervalSeconds;
    }

    public boolean isDockerExecMode() {
        String mode = ffmpegMode == null ? "" : ffmpegMode.trim();
        return mode.isEmpty() || "docker-exec".equalsIgnoreCase(mode);
    }
}
