package com.away.core.competition;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ClasificacionService {

    private static final ZoneId GUAYAQUIL = ZoneId.of("America/Guayaquil");

    private final TablaService tabla;
    private final FaseRepository fases;
    private final CruceRepository cruces;
    private final PartidoRepository partidos;
    private final JornadaRepository jornadas;
    private final GrupoRepository grupos;
    private final TeamEntryRepository entradas;

    public ClasificacionService(TablaService tabla, FaseRepository fases, CruceRepository cruces,
                                PartidoRepository partidos, JornadaRepository jornadas, GrupoRepository grupos,
                                TeamEntryRepository entradas) {
        this.entradas = entradas;
        this.tabla = tabla;
        this.fases = fases;
        this.cruces = cruces;
        this.partidos = partidos;
        this.jornadas = jornadas;
        this.grupos = grupos;
    }

    /**
     * Nombres de local y visita resueltos por cruce, con la misma lógica del cuadro.
     * Solo se incluyen lados que ya corresponden a un equipo.
     * Devuelve un mapa vacío si la última fecha de la fase de grupos no está cerrada.
     */
    @Transactional(readOnly = true)
    public Map<UUID, String[]> nombresPorCruce(UUID editionId, UUID categoryId) {
        Map<UUID, String[]> nombres = new HashMap<>();
        if (editionId == null || categoryId == null || !ultimaFechaGruposCerrada(categoryId)) {
            return nombres;
        }
        List<Fase> serie = fases.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO");
        if (serie.size() < 2) {
            return nombres;
        }
        LocalDate corte = ultimaFechaGrupos(categoryId, serie.get(0).getId());
        if (corte == null) {
            corte = LocalDate.now(GUAYAQUIL);
        }
        TablaViews.TablaView posiciones = tabla.listar(editionId, categoryId, corte);
        Map<String, String> puestos = new HashMap<>();
        for (TablaViews.GrupoView grupo : posiciones.getGrupos()) {
            for (TablaViews.FilaView fila : grupo.getEquipos()) {
                puestos.put(grupo.getId() + ":" + fila.getPosicion(), fila.getEquipo());
            }
        }
        Map<UUID, Grupo> grupoPorId = new HashMap<>();
        for (Grupo grupo : grupos.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO")) {
            grupoPorId.put(grupo.getId(), grupo);
        }
        Map<UUID, Jornada> jornadaPorId = new HashMap<>();
        for (Jornada jornada : jornadas.findByIdCategoriaAndEstadoOrderByNumeroAsc(categoryId, "ACTIVO")) {
            jornadaPorId.put(jornada.getId(), jornada);
        }
        List<Partido> partidosCategoria = partidos.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO");
        Map<UUID, Cruce> crucePorId = new HashMap<>();
        Map<UUID, List<Cruce>> crucesPorFase = new HashMap<>();
        for (Cruce cruce : cruces.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO")) {
            crucePorId.put(cruce.getId(), cruce);
            crucesPorFase.computeIfAbsent(cruce.getIdFase(), id -> new ArrayList<>()).add(cruce);
        }

        Map<UUID, Casillero> avanzado = new HashMap<>();
        for (Fase fase : serie.subList(1, serie.size())) {
            for (Cruce cruce : crucesPorFase.getOrDefault(fase.getId(), List.of())) {
                Casillero local = resolver(cruce, true, puestos, grupoPorId, avanzado);
                Casillero visita = resolver(cruce, false, puestos, grupoPorId, avanzado);
                nombres.put(cruce.getId(), new String[] {
                        local.equipo ? local.nombre : null,
                        visita.equipo ? visita.nombre : null
                });
                Marcador marcador = marcador(cruce, fase, partidosCategoria, jornadaPorId, LocalDate.MAX);
                if (marcador.decidido) {
                    Casillero ganador = marcador.localGana ? local : visita;
                    if (ganador.equipo && ganador.nombre != null) {
                        avanzado.put(cruce.getId(), ganador);
                    }
                } else if (paseDirecto(cruce, crucePorId)) {
                    // El cruce tiene un solo participante, que pasa directamente a la siguiente ronda.
                    Casillero pasa = tieneLado(cruce, true, crucePorId) ? local : visita;
                    if (pasa.equipo && pasa.nombre != null) {
                        avanzado.put(cruce.getId(), pasa);
                    }
                }
            }
        }
        return nombres;
    }

    /**
     * Identificadores de local y visita resueltos por cruce, con los mismos nombres de nombresPorCruce.
     * Los identificadores corresponden a los equipos inscritos en la categoría.
     */
    @Transactional(readOnly = true)
    public Map<UUID, UUID[]> equiposPorCruce(UUID editionId, UUID categoryId) {
        Map<UUID, UUID[]> equipos = new HashMap<>();
        Map<UUID, String[]> nombres = nombresPorCruce(editionId, categoryId);
        if (nombres.isEmpty()) {
            return equipos;
        }
        Map<String, UUID> porNombre = new HashMap<>();
        Set<String> repetidos = new HashSet<>();
        for (TeamEntry entrada : entradas.findByCategory_IdOrderByTeam_NameAsc(categoryId)) {
            Team equipo = entrada.getTeam();
            if (equipo == null || equipo.getName() == null || "ELIMINADO".equals(equipo.getEstado())) {
                continue;
            }
            if (porNombre.put(equipo.getName(), equipo.getId()) != null) {
                repetidos.add(equipo.getName());
            }
        }
        for (String nombre : repetidos) {
            porNombre.remove(nombre);
        }
        for (Map.Entry<UUID, String[]> entrada : nombres.entrySet()) {
            String[] lados = entrada.getValue();
            equipos.put(entrada.getKey(), new UUID[] {
                    lados[0] == null ? null : porNombre.get(lados[0]),
                    lados[1] == null ? null : porNombre.get(lados[1])
            });
        }
        return equipos;
    }

    private boolean paseDirecto(Cruce cruce, Map<UUID, Cruce> porId) {
        return tieneLado(cruce, true, porId) != tieneLado(cruce, false, porId);
    }

    private boolean tieneLado(Cruce cruce, boolean local, Map<UUID, Cruce> porId) {
        return tieneLado(cruce, local, porId, 0);
    }

    private boolean tieneLado(Cruce cruce, boolean local, Map<UUID, Cruce> porId, int profundidad) {
        if (cruce == null || profundidad > 20) {
            return false;
        }
        UUID grupoId = local ? cruce.getIdGrupoLocal() : cruce.getIdGrupoVisita();
        Integer posicion = local ? cruce.getPosicionLocal() : cruce.getPosicionVisita();
        if (grupoId != null && posicion != null) {
            return true;
        }
        UUID origenId = local ? cruce.getIdCruceOrigenLocal() : cruce.getIdCruceOrigenVisita();
        if (origenId == null) {
            return false;
        }
        Cruce origen = porId.get(origenId);
        return origen != null && (tieneLado(origen, true, porId, profundidad + 1)
                || tieneLado(origen, false, porId, profundidad + 1));
    }

    private boolean ultimaFechaGruposCerrada(UUID categoryId) {
        List<Fase> serie = fases.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO");
        if (serie.isEmpty()) {
            return false;
        }
        UUID faseGrupos = serie.get(0).getId();
        LocalDate ultima = ultimaFechaGrupos(categoryId, faseGrupos);
        if (ultima == null) {
            return false;
        }
        boolean alguna = false;
        for (Jornada jornada : jornadas.findByIdCategoriaAndEstadoOrderByNumeroAsc(categoryId, "ACTIVO")) {
            if (!faseGrupos.equals(jornada.getIdFase()) || !ultima.equals(jornada.getFecha())) {
                continue;
            }
            alguna = true;
            if (!"CERRADA".equals(jornada.getEstadoCierre())) {
                return false;
            }
        }
        return alguna;
    }

    private LocalDate ultimaFechaGrupos(UUID categoryId, UUID faseGrupos) {
        LocalDate ultima = null;
        for (Jornada jornada : jornadas.findByIdCategoriaAndEstadoOrderByNumeroAsc(categoryId, "ACTIVO")) {
            if (!faseGrupos.equals(jornada.getIdFase()) || jornada.getFecha() == null) {
                continue;
            }
            if (ultima == null || jornada.getFecha().isAfter(ultima)) {
                ultima = jornada.getFecha();
            }
        }
        return ultima;
    }

    @Transactional(readOnly = true)
    public ClasificacionViews.CuadroView cuadro(UUID editionId, UUID categoryId, LocalDate fecha) {
        LocalDate corte = fecha == null ? LocalDate.now(GUAYAQUIL) : fecha;
        TablaViews.TablaView posiciones = tabla.listar(editionId, categoryId, corte);

        List<Fase> serie = fases.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO");
        if (serie.size() < 2) {
            return new ClasificacionViews.CuadroView(corte, List.of());
        }
        List<Fase> eliminacion = serie.subList(1, serie.size());
        Map<UUID, Cruce> crucePorId = new HashMap<>();
        Map<UUID, List<Cruce>> crucesPorFase = new HashMap<>();
        for (Cruce cruce : cruces.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO")) {
            crucePorId.put(cruce.getId(), cruce);
            crucesPorFase.computeIfAbsent(cruce.getIdFase(), id -> new ArrayList<>()).add(cruce);
        }
        boolean hayCruces = false;
        for (Fase fase : eliminacion) {
            if (!crucesPorFase.getOrDefault(fase.getId(), List.of()).isEmpty()) {
                hayCruces = true;
                break;
            }
        }
        if (!hayCruces) {
            return new ClasificacionViews.CuadroView(corte, List.of());
        }

        Map<String, String> puestos = new HashMap<>();
        for (TablaViews.GrupoView grupo : posiciones.getGrupos()) {
            for (TablaViews.FilaView fila : grupo.getEquipos()) {
                puestos.put(grupo.getId() + ":" + fila.getPosicion(), fila.getEquipo());
            }
        }
        Map<UUID, Grupo> grupoPorId = new HashMap<>();
        for (Grupo grupo : grupos.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO")) {
            grupoPorId.put(grupo.getId(), grupo);
        }
        Map<UUID, Jornada> jornadaPorId = new HashMap<>();
        for (Jornada jornada : jornadas.findByIdCategoriaAndEstadoOrderByNumeroAsc(categoryId, "ACTIVO")) {
            jornadaPorId.put(jornada.getId(), jornada);
        }
        List<Partido> partidosCategoria = partidos.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO");

        Map<UUID, Casillero> avanzado = new HashMap<>();
        Map<UUID, Marcador> marcadores = new HashMap<>();
        Map<UUID, Casillero> localDe = new HashMap<>();
        Map<UUID, Casillero> visitaDe = new HashMap<>();
        for (Fase fase : eliminacion) {
            for (Cruce cruce : crucesPorFase.getOrDefault(fase.getId(), List.of())) {
                Casillero local = resolver(cruce, true, puestos, grupoPorId, avanzado);
                Casillero visita = resolver(cruce, false, puestos, grupoPorId, avanzado);
                Marcador marcador = marcador(cruce, fase, partidosCategoria, jornadaPorId, corte);
                localDe.put(cruce.getId(), local);
                visitaDe.put(cruce.getId(), visita);
                marcadores.put(cruce.getId(), marcador);
                if (marcador.decidido) {
                    Casillero ganador = marcador.localGana ? local : visita;
                    if (ganador.equipo && ganador.nombre != null) {
                        avanzado.put(cruce.getId(), ganador);
                    }
                } else if (paseDirecto(cruce, crucePorId)) {
                    Casillero pasa = tieneLado(cruce, true, crucePorId) ? local : visita;
                    if (pasa.nombre != null) {
                        avanzado.put(cruce.getId(), pasa);
                    }
                }
            }
        }

        Set<UUID> izquierda = new HashSet<>();
        Set<UUID> derecha = new HashSet<>();
        boolean primera = true;
        for (Fase fase : eliminacion) {
            List<Cruce> deFase = crucesPorFase.getOrDefault(fase.getId(), List.of());
            if (deFase.isEmpty() || deFase.size() == 1) {
                continue;
            }
            if (primera) {
                int mitad = deFase.size() / 2;
                for (int indice = 0; indice < deFase.size(); indice++) {
                    if (indice < mitad) {
                        izquierda.add(deFase.get(indice).getId());
                    } else {
                        derecha.add(deFase.get(indice).getId());
                    }
                }
                primera = false;
                continue;
            }
            List<Cruce> libres = new ArrayList<>();
            for (Cruce cruce : deFase) {
                boolean enIzquierda = izquierda.contains(cruce.getIdCruceOrigenLocal())
                        || izquierda.contains(cruce.getIdCruceOrigenVisita());
                boolean enDerecha = derecha.contains(cruce.getIdCruceOrigenLocal())
                        || derecha.contains(cruce.getIdCruceOrigenVisita());
                if (enIzquierda && !enDerecha) {
                    izquierda.add(cruce.getId());
                } else if (enDerecha && !enIzquierda) {
                    derecha.add(cruce.getId());
                } else {
                    libres.add(cruce);
                }
            }
            int mitad = libres.size() / 2;
            for (int indice = 0; indice < libres.size(); indice++) {
                if (indice < mitad) {
                    izquierda.add(libres.get(indice).getId());
                } else {
                    derecha.add(libres.get(indice).getId());
                }
            }
        }

        List<ClasificacionViews.RondaView> rondas = new ArrayList<>();
        for (Fase fase : eliminacion) {
            List<Cruce> deFase = crucesPorFase.getOrDefault(fase.getId(), List.of());
            if (deFase.isEmpty()) {
                continue;
            }
            if (deFase.size() == 1) {
                rondas.add(ronda(fase, "CENTRO", deFase, crucePorId, localDe, visitaDe, marcadores));
                continue;
            }
            List<Cruce> ladoIzquierdo = new ArrayList<>();
            List<Cruce> ladoDerecho = new ArrayList<>();
            for (Cruce cruce : deFase) {
                if (izquierda.contains(cruce.getId())) {
                    ladoIzquierdo.add(cruce);
                } else {
                    ladoDerecho.add(cruce);
                }
            }
            if (!ladoIzquierdo.isEmpty()) {
                rondas.add(ronda(fase, "IZQUIERDA", ladoIzquierdo, crucePorId, localDe, visitaDe, marcadores));
            }
            if (!ladoDerecho.isEmpty()) {
                rondas.add(ronda(fase, "DERECHA", ladoDerecho, crucePorId, localDe, visitaDe, marcadores));
            }
        }
        return new ClasificacionViews.CuadroView(corte, rondas);
    }

    private ClasificacionViews.RondaView ronda(Fase fase, String lado, List<Cruce> serie,
                                               Map<UUID, Cruce> crucePorId,
                                               Map<UUID, Casillero> localDe, Map<UUID, Casillero> visitaDe,
                                               Map<UUID, Marcador> marcadores) {
        List<ClasificacionViews.LlaveView> llaves = new ArrayList<>();
        for (Cruce cruce : serie) {
            Casillero local = localDe.get(cruce.getId());
            Casillero visita = visitaDe.get(cruce.getId());
            Marcador marcador = marcadores.get(cruce.getId());
            llaves.add(new ClasificacionViews.LlaveView(
                    cruce.getId().toString(),
                    local.nombre,
                    visita.nombre,
                    local.equipo,
                    visita.equipo,
                    marcador.completo ? marcador.golesLocal : null,
                    marcador.completo ? marcador.golesVisita : null,
                    tieneLado(cruce, true, crucePorId),
                    tieneLado(cruce, false, crucePorId)));
        }
        return new ClasificacionViews.RondaView(fase.getNombre(), fase.getOrden(), lado, llaves);
    }

    private Casillero resolver(Cruce cruce, boolean local, Map<String, String> puestos,
                               Map<UUID, Grupo> grupoPorId, Map<UUID, Casillero> avanzado) {
        UUID origen = local ? cruce.getIdCruceOrigenLocal() : cruce.getIdCruceOrigenVisita();
        if (origen != null) {
            Casillero siguiente = avanzado.get(origen);
            return siguiente == null ? Casillero.vacio() : siguiente;
        }
        UUID grupoId = local ? cruce.getIdGrupoLocal() : cruce.getIdGrupoVisita();
        Integer posicion = local ? cruce.getPosicionLocal() : cruce.getPosicionVisita();
        if (grupoId != null && posicion != null) {
            String equipo = puestos.get(grupoId + ":" + posicion);
            if (equipo != null) {
                return new Casillero(equipo, true);
            }
            return new Casillero(etiqueta(grupoPorId.get(grupoId), posicion), false);
        }
        return Casillero.vacio();
    }

    private Marcador marcador(Cruce cruce, Fase fase, List<Partido> partidos, Map<UUID, Jornada> jornadas,
                              LocalDate corte) {
        boolean idaYVuelta = "IDA_Y_VUELTA".equals(fase.getModalidad());
        int golesLocal = 0;
        int golesVisita = 0;
        int ida = 0;
        int vuelta = 0;
        for (Partido partido : partidos) {
            if (!cruce.getId().equals(partido.getIdCruce())) {
                continue;
            }
            if (partido.getGolesLocal() == null || partido.getGolesVisita() == null) {
                continue;
            }
            Jornada jornada = jornadas.get(partido.getIdJornada());
            LocalDate dia = partido.getFecha() != null ? partido.getFecha() : jornada == null ? null : jornada.getFecha();
            if (dia == null || dia.isAfter(corte)) {
                continue;
            }
            boolean esVuelta = jornada != null && jornada.getNombre() != null && jornada.getNombre().endsWith(" VUELTA");
            if (esVuelta) {
                vuelta++;
                golesLocal += partido.getGolesVisita();
                golesVisita += partido.getGolesLocal();
            } else {
                ida++;
                golesLocal += partido.getGolesLocal();
                golesVisita += partido.getGolesVisita();
            }
        }
        boolean completo = idaYVuelta ? ida > 0 && vuelta > 0 : ida > 0;
        boolean decidido = completo && golesLocal != golesVisita;
        boolean localGana = golesLocal > golesVisita;
        if (completo && golesLocal == golesVisita) {
            Boolean ganadorPenales = ganadorPorPenales(cruce, partidos, jornadas, corte);
            if (ganadorPenales != null) {
                decidido = true;
                localGana = ganadorPenales;
            }
        }
        return new Marcador(golesLocal, golesVisita, completo, decidido, localGana);
    }

    /**
     * Si el marcador global está empatado, los penales registrados en un partido del cruce
     * definen al ganador. Devuelve true si gana el local del cruce, false si gana la visita,
     * y null si no hay penales que definan un ganador.
     */
    private Boolean ganadorPorPenales(Cruce cruce, List<Partido> partidos, Map<UUID, Jornada> jornadas,
                                      LocalDate corte) {
        Boolean ganador = null;
        boolean desdeVuelta = false;
        for (Partido partido : partidos) {
            if (!cruce.getId().equals(partido.getIdCruce())) {
                continue;
            }
            if (partido.getGolesLocal() == null || partido.getGolesVisita() == null
                    || !partido.getGolesLocal().equals(partido.getGolesVisita())) {
                continue;
            }
            Integer penalesLocal = partido.getPenalesLocal();
            Integer penalesVisita = partido.getPenalesVisita();
            if (penalesLocal == null || penalesVisita == null || penalesLocal.equals(penalesVisita)) {
                continue;
            }
            Jornada jornada = jornadas.get(partido.getIdJornada());
            LocalDate dia = partido.getFecha() != null ? partido.getFecha() : jornada == null ? null : jornada.getFecha();
            if (dia == null || dia.isAfter(corte)) {
                continue;
            }
            boolean esVuelta = jornada != null && jornada.getNombre() != null && jornada.getNombre().endsWith(" VUELTA");
            if (ganador != null && desdeVuelta && !esVuelta) {
                continue;
            }
            boolean ganaLocalPartido = penalesLocal > penalesVisita;
            ganador = esVuelta ? !ganaLocalPartido : ganaLocalPartido;
            desdeVuelta = esVuelta;
        }
        return ganador;
    }

    private String etiqueta(Grupo grupo, int posicion) {
        String nombre = grupo == null || grupo.getNombre() == null ? "GRUPO" : grupo.getNombre();
        return posicion + "º " + nombre;
    }

    private static final class Casillero {
        private final String nombre;
        private final boolean equipo;

        private Casillero(String nombre, boolean equipo) {
            this.nombre = nombre;
            this.equipo = equipo;
        }

        private static Casillero vacio() {
            return new Casillero(null, false);
        }
    }

    private static final class Marcador {
        private final int golesLocal;
        private final int golesVisita;
        private final boolean completo;
        private final boolean decidido;
        private final boolean localGana;

        private Marcador(int golesLocal, int golesVisita, boolean completo, boolean decidido, boolean localGana) {
            this.golesLocal = golesLocal;
            this.golesVisita = golesVisita;
            this.completo = completo;
            this.decidido = decidido;
            this.localGana = localGana;
        }
    }
}
