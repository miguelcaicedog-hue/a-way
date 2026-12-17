package com.away.core.tiktok;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

@Service
public class TikTokOAuthService {

    private final TikTokProperties properties;
    private final TikTokOauthTokenRepository tokens;
    private final TikTokAccess access;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(30)).build();
    private final ObjectMapper mapper = new ObjectMapper();

    public TikTokOAuthService(TikTokProperties properties, TikTokOauthTokenRepository tokens, TikTokAccess access) {
        this.properties = properties;
        this.tokens = tokens;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public TikTokViews.OauthEstadoView estado(UUID leagueId) {
        access.assertRead(leagueId);
        Optional<TikTokOauthToken> actual = tokens.findByIdLigaAndEstado(leagueId, "ACTIVO");
        if (!actual.isPresent()) {
            return new TikTokViews.OauthEstadoView(false, null, null, null, null, null);
        }
        TikTokOauthToken token = actual.get();
        return new TikTokViews.OauthEstadoView(true, token.getOpenId(), token.getDisplayName(),
                token.getUsername(), token.getAvatarUrl(), token.getScopes());
    }

    @Transactional(readOnly = true)
    public TikTokViews.OauthUrlView authorizeUrl(UUID leagueId) {
        access.assertWrite(leagueId);
        asegurarCredenciales();
        String state = firmarEstado(leagueId);
        String url = UriComponentsBuilder
                .fromHttpUrl("https://www.tiktok.com/v2/auth/authorize/")
                .queryParam("client_key", properties.getClientKey())
                .queryParam("scope", properties.getScopes())
                .queryParam("response_type", "code")
                .queryParam("redirect_uri", properties.getRedirectUri())
                .queryParam("state", state)
                .build(true)
                .toUriString();
        return new TikTokViews.OauthUrlView(url);
    }

    @Transactional
    public String completarCallback(String code, String state) {
        UUID leagueId = validarEstado(state);
        asegurarCredenciales();
        try {
            JsonNode tokenJson = intercambiarCodigo(code);
            String accessToken = text(tokenJson, "access_token");
            String refreshToken = text(tokenJson, "refresh_token");
            String openId = text(tokenJson, "open_id");
            String scope = text(tokenJson, "scope");
            long expiresIn = tokenJson.path("expires_in").asLong(86400L);
            if (accessToken == null || refreshToken == null || openId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "TikTok no devolvió tokens válidos");
            }
            JsonNode user = usuarioInfo(accessToken);

            Optional<TikTokOauthToken> existente = tokens.findByIdLigaAndEstado(leagueId, "ACTIVO");
            TikTokOauthToken token = existente.orElseGet(TikTokOauthToken::new);
            boolean nuevo = !existente.isPresent();
            if (nuevo) {
                token.setId(UUID.randomUUID());
                token.setIdLiga(leagueId);
                token.setEstado("ACTIVO");
                access.auditarNuevo(token, "tiktok-oauth");
            } else {
                access.auditar(token, "tiktok-oauth");
            }
            token.setOpenId(openId);
            token.setAccessToken(accessToken);
            token.setRefreshToken(refreshToken);
            token.setExpiresAt(OffsetDateTime.now().plusSeconds(Math.max(60L, expiresIn - 60L)));
            token.setScopes(scope == null ? properties.getScopes() : scope);
            token.setDisplayName(text(user, "data", "user", "display_name"));
            token.setUsername(text(user, "data", "user", "username"));
            token.setAvatarUrl(text(user, "data", "user", "avatar_url"));
            tokens.save(token);

            return UriComponentsBuilder.fromHttpUrl(properties.getSuccessRedirect())
                    .queryParam("tiktok", "ok")
                    .queryParam("leagueId", leagueId.toString())
                    .build(true)
                    .toUriString();
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "No se pudo completar el OAuth de TikTok: " + ex.getMessage());
        }
    }

    @Transactional
    public void desconectar(UUID leagueId) {
        access.assertWrite(leagueId);
        TikTokOauthToken token = tokens.findByIdLigaAndEstado(leagueId, "ACTIVO")
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La liga no tiene cuenta TikTok conectada"));
        token.setEstado("ELIMINADO");
        access.auditar(token, access.usuario());
        tokens.save(token);
    }

    @Transactional
    public String accessTokenVigente(UUID leagueId) {
        TikTokOauthToken token = tokens.findByIdLigaAndEstado(leagueId, "ACTIVO")
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Conecta una cuenta TikTok en la ficha de la liga"));
        if (token.getExpiresAt().isAfter(OffsetDateTime.now().plusMinutes(2))) {
            return token.getAccessToken();
        }
        try {
            JsonNode refreshed = refrescar(token.getRefreshToken());
            String accessToken = text(refreshed, "access_token");
            String refreshToken = text(refreshed, "refresh_token");
            long expiresIn = refreshed.path("expires_in").asLong(86400L);
            if (accessToken == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "TikTok no renovó el access_token");
            }
            token.setAccessToken(accessToken);
            if (refreshToken != null && !refreshToken.isEmpty()) {
                token.setRefreshToken(refreshToken);
            }
            token.setExpiresAt(OffsetDateTime.now().plusSeconds(Math.max(60L, expiresIn - 60L)));
            String scope = text(refreshed, "scope");
            if (scope != null) {
                token.setScopes(scope);
            }
            access.auditar(token, "tiktok-refresh");
            tokens.save(token);
            return token.getAccessToken();
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "No se pudo renovar el token de TikTok: " + ex.getMessage());
        }
    }

    private JsonNode intercambiarCodigo(String code) throws Exception {
        String body = "client_key=" + enc(properties.getClientKey())
                + "&client_secret=" + enc(properties.getClientSecret())
                + "&code=" + enc(code)
                + "&grant_type=authorization_code"
                + "&redirect_uri=" + enc(properties.getRedirectUri());
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://open.tiktokapis.com/v2/oauth/token/"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode json = mapper.readTree(response.body());
        if (json.has("error") && json.get("error").isTextual()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "OAuth TikTok: " + json.path("error").asText() + " " + json.path("error_description").asText(""));
        }
        if (json.has("error") && json.get("error").isObject()) {
            String codeErr = text(json, "error", "code");
            if (codeErr != null && !"ok".equalsIgnoreCase(codeErr)) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "OAuth TikTok: " + text(json, "error", "message"));
            }
        }
        return json.has("data") ? json.get("data") : json;
    }

    private JsonNode refrescar(String refreshToken) throws Exception {
        String body = "client_key=" + enc(properties.getClientKey())
                + "&client_secret=" + enc(properties.getClientSecret())
                + "&grant_type=refresh_token"
                + "&refresh_token=" + enc(refreshToken);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://open.tiktokapis.com/v2/oauth/token/"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        JsonNode json = mapper.readTree(response.body());
        return json.has("data") ? json.get("data") : json;
    }

    private JsonNode usuarioInfo(String accessToken) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("https://open.tiktokapis.com/v2/user/info/?fields=open_id,union_id,avatar_url,display_name,username"))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        return mapper.readTree(response.body());
    }

    private void asegurarCredenciales() {
        if (isBlank(properties.getClientKey()) || isBlank(properties.getClientSecret())
                || isBlank(properties.getRedirectUri())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Configura TIKTOK_CLIENT_KEY, TIKTOK_CLIENT_SECRET y TIKTOK_REDIRECT_URI");
        }
    }

    private String firmarEstado(UUID leagueId) {
        long ts = System.currentTimeMillis();
        String payload = leagueId + "|" + ts;
        String firma = hmac(payload);
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString((payload + "|" + firma).getBytes(StandardCharsets.UTF_8));
    }

    private UUID validarEstado(String state) {
        if (isBlank(state)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "State OAuth inválido");
        }
        try {
            String decoded = new String(Base64.getUrlDecoder().decode(state), StandardCharsets.UTF_8);
            String[] parts = decoded.split("\\|");
            if (parts.length != 3) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "State OAuth inválido");
            }
            String payload = parts[0] + "|" + parts[1];
            if (!hmac(payload).equals(parts[2])) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "State OAuth alterado");
            }
            long ts = Long.parseLong(parts[1]);
            if (Math.abs(System.currentTimeMillis() - ts) > Duration.ofMinutes(15).toMillis()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "State OAuth expirado");
            }
            return UUID.fromString(parts[0]);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "State OAuth inválido");
        }
    }

    private String hmac(String payload) {
        try {
            String secret = properties.getClientSecret();
            if (isBlank(secret)) {
                secret = "away-tiktok";
            }
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : raw) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String text(JsonNode root, String... path) {
        JsonNode node = root;
        for (String key : path) {
            if (node == null) {
                return null;
            }
            node = node.get(key);
        }
        return node == null || node.isNull() ? null : node.asText();
    }
}
