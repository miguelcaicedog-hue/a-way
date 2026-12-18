package com.away.core.tiktok;

import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import javax.validation.Valid;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/tiktok")
public class TikTokController {

    private final TikTokOAuthService oauth;
    private final TikTokVideoService videos;
    private final TikTokEnvioAutoService envioAuto;

    public TikTokController(TikTokOAuthService oauth, TikTokVideoService videos, TikTokEnvioAutoService envioAuto) {
        this.oauth = oauth;
        this.videos = videos;
        this.envioAuto = envioAuto;
    }

    @GetMapping("/oauth/url")
    public TikTokViews.OauthUrlView oauthUrl(@RequestParam UUID leagueId) {
        return oauth.authorizeUrl(leagueId);
    }

    @GetMapping("/oauth/estado")
    public TikTokViews.OauthEstadoView oauthEstado(@RequestParam UUID leagueId) {
        return oauth.estado(leagueId);
    }

    @GetMapping("/oauth/callback")
    public RedirectView oauthCallback(@RequestParam("code") String code,
                                      @RequestParam("state") String state) {
        String redirect = oauth.completarCallback(code, state);
        return new RedirectView(redirect);
    }

    @DeleteMapping("/oauth")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desconectar(@RequestParam UUID leagueId) {
        oauth.desconectar(leagueId);
    }

    @GetMapping("/cargas")
    public List<TikTokViews.CargaView> listarCargas(@RequestParam UUID leagueId,
                                                    @RequestParam UUID editionId) {
        return videos.listarCargas(leagueId, editionId);
    }

    @PostMapping("/cargas")
    public TikTokViews.CargaView crearCarga(@Valid @RequestBody TikTokViews.CargaCreateRequest request) {
        return videos.crearCarga(request);
    }

    @PutMapping("/cargas/{id}")
    public TikTokViews.CargaView actualizarCarga(@PathVariable UUID id,
                                                 @RequestBody TikTokViews.DescripcionRequest request) {
        return videos.actualizarDescripcionCarga(id, request);
    }

    @DeleteMapping("/cargas/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarCarga(@PathVariable UUID id) {
        videos.eliminarCarga(id);
    }

    @PostMapping("/cargas/{id}/sincronizar-estados")
    public TikTokViews.CargaView sincronizarEstados(@PathVariable UUID id) {
        return videos.sincronizarEstadosCarga(id);
    }

    @GetMapping("/cargas/{id}/envio-auto")
    public ResponseEntity<TikTokViews.TrabajoEnvioView> envioAutoEstado(@PathVariable UUID id) {
        TikTokViews.TrabajoEnvioView vista = envioAuto.obtener(id);
        if (vista == null) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(vista);
    }

    @PostMapping("/cargas/{id}/envio-auto/iniciar")
    public TikTokViews.TrabajoEnvioView envioAutoIniciar(@PathVariable UUID id,
                                                         @RequestBody(required = false)
                                                         TikTokViews.EnvioAutoIniciarRequest request) {
        TikTokViews.TrabajoEnvioView iniciado = envioAuto.iniciar(id, request == null
                ? new TikTokViews.EnvioAutoIniciarRequest()
                : request);
        envioAuto.procesarUno(iniciado.getId());
        TikTokViews.TrabajoEnvioView actual = envioAuto.obtener(id);
        return actual == null ? iniciado : actual;
    }

    @PostMapping("/cargas/{id}/envio-auto/pausar")
    public TikTokViews.TrabajoEnvioView envioAutoPausar(@PathVariable UUID id) {
        return envioAuto.pausar(id);
    }

    @PostMapping("/cargas/{id}/envio-auto/reanudar")
    public TikTokViews.TrabajoEnvioView envioAutoReanudar(@PathVariable UUID id) {
        TikTokViews.TrabajoEnvioView reanudado = envioAuto.reanudar(id);
        envioAuto.procesarUno(reanudado.getId());
        TikTokViews.TrabajoEnvioView actual = envioAuto.obtener(id);
        return actual == null ? reanudado : actual;
    }

    @PostMapping("/cargas/{id}/envio-auto/cancelar")
    public TikTokViews.TrabajoEnvioView envioAutoCancelar(@PathVariable UUID id) {
        return envioAuto.cancelar(id);
    }

    @GetMapping("/videos")
    public List<TikTokViews.VideoView> listar(@RequestParam UUID leagueId) {
        return videos.listar(leagueId);
    }

    @GetMapping("/videos/cupos")
    public TikTokViews.CuposView cupos(@RequestParam UUID leagueId) {
        return videos.cupos(leagueId);
    }

    @PostMapping("/videos/escanear")
    public TikTokViews.CargaView escanear(@Valid @RequestBody TikTokViews.EscaneoRequest request) {
        return videos.escanear(request);
    }

    @PutMapping("/videos/{id}")
    public TikTokViews.VideoView actualizar(@PathVariable UUID id,
                                            @RequestBody TikTokViews.DescripcionRequest request) {
        return videos.actualizarDescripcion(id, request);
    }

    @DeleteMapping("/videos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable UUID id) {
        videos.eliminarVideo(id);
    }

    @GetMapping("/videos/{id}/preview")
    public ResponseEntity<Resource> preview(@PathVariable UUID id) {
        return videos.preview(id);
    }

    @PostMapping("/videos/{id}/enviar")
    public TikTokViews.EnvioResultadoView enviarUno(@PathVariable UUID id) {
        return videos.enviarUno(id);
    }

    @PostMapping("/videos/enviar")
    public List<TikTokViews.EnvioResultadoView> enviar(@Valid @RequestBody TikTokViews.IdsRequest request) {
        return videos.enviar(request);
    }

    @PostMapping("/videos/marcar-publicado")
    public List<TikTokViews.VideoView> marcarPublicado(@Valid @RequestBody TikTokViews.IdsRequest request) {
        return videos.marcarPublicado(request);
    }
}
