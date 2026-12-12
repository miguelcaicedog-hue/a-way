package com.away.core.competition;

import com.away.core.auth.League;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class ReporteCalendarioService {

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter GENERADO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final ZoneId ZONA = ZoneId.of("America/Guayaquil");

    private final CalendarioService calendario;
    private final CategoryRepository categories;

    public ReporteCalendarioService(CalendarioService calendario, CategoryRepository categories) {
        this.calendario = calendario;
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public byte[] calendario(UUID categoryId, UUID groupId, boolean todos, LocalDate desde) {
        Category category = categories.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La categoría no existe"));
        CalendarioPanelView panel = calendario.panel(categoryId, groupId, todos);
        String nombreGrupo = "TODOS";
        if (!todos) {
            UUID elegido = panel.getGroupId();
            if (elegido != null) {
                for (CalendarioGrupoView grupo : panel.getGrupos()) {
                    if (elegido.equals(grupo.getId())) {
                        nombreGrupo = grupo.getNombre();
                        break;
                    }
                }
            }
        }
        return ReportePdf.deHtml(documento(
                category.getEdition().getLeague(),
                panel.getCategoryName(),
                nombreGrupo,
                desde,
                cuerpo(panel, desde)), 210, 297);
    }

    private String cuerpo(CalendarioPanelView panel, LocalDate desde) {
        Map<LocalDate, Map<JornadaView, List<PartidoView>>> porFecha = new TreeMap<>(
                Comparator.nullsLast(Comparator.naturalOrder()));
        for (JornadaView jornada : panel.getJornadas()) {
            for (PartidoView partido : jornada.getPartidos()) {
                LocalDate fecha = partido.getFecha() != null ? partido.getFecha() : jornada.getFecha();
                if (desde != null && (fecha == null || fecha.isBefore(desde))) {
                    continue;
                }
                porFecha
                        .computeIfAbsent(fecha, key -> new LinkedHashMap<>())
                        .computeIfAbsent(jornada, key -> new ArrayList<>())
                        .add(partido);
            }
        }
        if (porFecha.isEmpty()) {
            return "<p class=\"vacio\">No hay partidos.</p>";
        }
        StringBuilder html = new StringBuilder();
        for (Map.Entry<LocalDate, Map<JornadaView, List<PartidoView>>> dia : porFecha.entrySet()) {
            html.append("<div class=\"bloque\"><h2 class=\"fecha\">")
                    .append(dia.getKey() == null ? "SIN FECHA" : dia.getKey().format(DIA))
                    .append("</h2>");
            for (Map.Entry<JornadaView, List<PartidoView>> bloque : dia.getValue().entrySet()) {
                html.append("<div class=\"jornada\"><h3 class=\"jornada\">")
                        .append(esc(bloque.getKey().getNombre()))
                        .append("</h3><div class=\"partidos\">")
                        .append("<table><thead><tr><th>Local</th><th>Visita</th></tr></thead><tbody>");
                for (PartidoView partido : bloque.getValue()) {
                    html.append("<tr>")
                            .append("<td>").append(esc(partido.getTextoLocal())).append("</td>")
                            .append("<td>").append(esc(partido.getTextoVisita())).append("</td>")
                            .append("</tr>");
                }
                html.append("</tbody></table></div></div>");
            }
            html.append("</div>");
        }
        return html.toString();
    }

    private String documento(League liga, String categoria, String grupo, LocalDate desde, String cuerpo) {
        String logo = "";
        if (liga.getLogo() != null && liga.getLogo().length > 0) {
            String tipo = liga.getLogoContentType() == null ? "image/png" : liga.getLogoContentType();
            logo = "<img class=\"logo\" src=\"data:" + tipo + ";base64,"
                    + Base64.getEncoder().encodeToString(liga.getLogo()) + "\" alt=\"\"/>";
        }
        StringBuilder sub = new StringBuilder();
        sub.append("<p class=\"sub\">CATEGORIA: ").append(esc(categoria)).append("</p>");
        sub.append("<p class=\"sub\">GRUPO : ").append(esc(grupo)).append("</p>");
        if (desde != null) {
            sub.append("<p class=\"sub\">Desde ").append(desde.format(DIA)).append("</p>");
        }
        return "<html><head><meta charset=\"utf-8\"/><style>"
                + "@page { size: 210mm 297mm; margin: 10mm 8mm 10mm; @bottom-center { content: counter(page); font-size: 9px; } }"
                + "body { font-family: sans-serif; font-size: 10px; color: #163a5f; }"
                + ".cabeza { text-align: center; margin-bottom: 12px; }"
                + ".logo { height: 58px; }"
                + "h1 { font-size: 16px; margin: 6px 0 0; }"
                + ".bloque { page-break-inside: avoid; margin-bottom: 10px; }"
                + "h2.fecha { font-size: 13px; margin: 14px 0 8px; padding: 6px 10px; background: #163a5f; color: white;"
                + " border-radius: 3px; page-break-after: avoid; }"
                + "div.jornada { margin: 0 0 8px 10mm; page-break-inside: avoid; }"
                + "h3.jornada { font-size: 11px; margin: 0 0 4px; padding: 4px 8px; background: #e8eef5; color: #163a5f;"
                + " border-left: 4px solid #5b8ab5; page-break-after: avoid; }"
                + "div.partidos { margin-left: 8mm; }"
                + "p.sub { margin: 2px 0 0; font-weight: 700; }"
                + "p.generado { margin: 2px 0 0; font-size: 9px; }"
                + "p.vacio { font-weight: 700; }"
                + "table { width: 100%; border-collapse: collapse; margin: 0 0 8px; page-break-inside: avoid; }"
                + "thead { display: table-header-group; }"
                + "tr { page-break-inside: avoid; }"
                + "th, td { border: 1px solid #163a5f; padding: 3px 4px; vertical-align: top; }"
                + "th { background: #163a5f; color: white; }"
                + "</style></head><body><div class=\"cabeza\">" + logo
                + "<h1>" + esc(liga.getName()) + "</h1>"
                + "<p class=\"sub\">CALENDARIO</p>"
                + sub
                + "<p class=\"generado\">" + ZonedDateTime.now(ZONA).format(GENERADO) + "</p></div>"
                + cuerpo + "</body></html>";
    }

    private String esc(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
