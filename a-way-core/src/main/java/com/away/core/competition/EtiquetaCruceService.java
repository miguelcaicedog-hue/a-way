package com.away.core.competition;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class EtiquetaCruceService {

    private final FaseRepository fases;
    private final CruceRepository cruces;
    private final PartidoRepository partidos;
    private final JornadaRepository jornadas;

    public EtiquetaCruceService(FaseRepository fases, CruceRepository cruces, PartidoRepository partidos,
                                JornadaRepository jornadas) {
        this.fases = fases;
        this.cruces = cruces;
        this.partidos = partidos;
        this.jornadas = jornadas;
    }

    /**
     * Etiqueta del participante pendiente que viene del ganador de otro cruce.
     * En la final se usa FINALISTA 1 o FINALISTA 2. En las demás llaves se usa
     * el nombre de la fase de origen y el número del partido programado.
     * Si el cruce de destino no se conoce, se conserva el orden interno del origen.
     */
    @Transactional(readOnly = true)
    public String etiquetaGanador(Cruce origen, Cruce destino, boolean ladoLocalDestino) {
        if (origen == null) {
            return null;
        }
        if (destino == null) {
            return "GANADOR " + origen.getOrden();
        }
        Map<UUID, Fase> fasesCategoria = new HashMap<>();
        for (Fase fase : fases.findByIdCategoriaAndEstadoOrderByOrdenAsc(origen.getIdCategoria(), "ACTIVO")) {
            fasesCategoria.put(fase.getId(), fase);
        }
        Fase faseDestino = fasesCategoria.get(destino.getIdFase());
        if (faseDestino != null && esFinal(faseDestino.getNombre())) {
            return "FINALISTA " + (ladoLocalDestino ? 1 : 2);
        }
        Fase faseOrigen = fasesCategoria.get(origen.getIdFase());
        String nombreFase = faseOrigen == null || faseOrigen.getNombre() == null
                ? ""
                : faseOrigen.getNombre().trim().toUpperCase(Locale.forLanguageTag("es"));
        int numero = numeroPartido(origen);
        if (nombreFase.isEmpty()) {
            return "GANADOR " + numero;
        }
        return "GANADOR " + nombreFase + " " + numero;
    }

    /**
     * Etiqueta pendiente de un lado del partido, cuando ese lado proviene del ganador
     * de un cruce anterior con dos participantes. Devuelve null si el lado no corresponde
     * a un ganador pendiente.
     */
    @Transactional(readOnly = true)
    public String etiquetaPendiente(Partido partido, boolean local) {
        if (partido == null || partido.getIdCruce() == null) {
            return null;
        }
        Cruce destino = cruces.findById(partido.getIdCruce()).orElse(null);
        if (destino == null || !"ACTIVO".equals(destino.getEstado())) {
            return null;
        }
        Jornada jornada = jornadas.findById(partido.getIdJornada()).orElse(null);
        boolean vuelta = jornada != null && jornada.getNombre() != null && jornada.getNombre().endsWith(" VUELTA");
        boolean ladoCruce = vuelta ? !local : local;
        Integer posicion = ladoCruce ? destino.getPosicionLocal() : destino.getPosicionVisita();
        UUID grupoId = ladoCruce ? destino.getIdGrupoLocal() : destino.getIdGrupoVisita();
        if (posicion != null && grupoId != null) {
            return null;
        }
        UUID origenId = ladoCruce ? destino.getIdCruceOrigenLocal() : destino.getIdCruceOrigenVisita();
        Map<UUID, Cruce> crucePorId = crucesActivos(destino.getIdCategoria());
        return etiquetaDesdeOrigen(origenId, destino, ladoCruce, crucePorId, 0);
    }

    private String etiquetaDesdeOrigen(UUID origenId, Cruce destino, boolean ladoLocalDestino,
                                       Map<UUID, Cruce> crucePorId, int profundidad) {
        if (origenId == null || profundidad > 20) {
            return null;
        }
        Cruce origen = crucePorId.get(origenId);
        if (origen == null || !"ACTIVO".equals(origen.getEstado())) {
            return null;
        }
        if (tieneDosParticipantes(origen, crucePorId)) {
            return etiquetaGanador(origen, destino, ladoLocalDestino);
        }
        // Un pase directo transmite el participante de su único lado.
        boolean local = tieneLado(origen, true, crucePorId);
        if (!local && !tieneLado(origen, false, crucePorId)) {
            return null;
        }
        Integer posicion = local ? origen.getPosicionLocal() : origen.getPosicionVisita();
        UUID grupoId = local ? origen.getIdGrupoLocal() : origen.getIdGrupoVisita();
        if (posicion != null && grupoId != null) {
            return null;
        }
        UUID anterior = local ? origen.getIdCruceOrigenLocal() : origen.getIdCruceOrigenVisita();
        return etiquetaDesdeOrigen(anterior, destino, ladoLocalDestino, crucePorId, profundidad + 1);
    }

    private boolean esFinal(String nombre) {
        return nombre != null && "FINAL".equals(nombre.trim().toUpperCase(Locale.ROOT));
    }

    private Map<UUID, Cruce> crucesActivos(UUID categoryId) {
        Map<UUID, Cruce> porId = new HashMap<>();
        for (Cruce cruce : cruces.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO")) {
            porId.put(cruce.getId(), cruce);
        }
        return porId;
    }

    private boolean tieneDosParticipantes(Cruce cruce, Map<UUID, Cruce> porId) {
        return tieneLado(cruce, true, porId) && tieneLado(cruce, false, porId);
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

    private int numeroPartido(Cruce origen) {
        Map<UUID, Cruce> crucePorId = crucesActivos(origen.getIdCategoria());
        List<Cruce> jugados = new ArrayList<>();
        for (Cruce cruce : cruces.findByIdFaseAndEstadoOrderByOrdenAsc(origen.getIdFase(), "ACTIVO")) {
            if (tieneDosParticipantes(cruce, crucePorId)) {
                jugados.add(cruce);
            }
        }
        Map<UUID, Jornada> jornadasCategoria = new HashMap<>();
        for (Jornada jornada : jornadas.findByIdCategoriaAndEstadoOrderByNumeroAsc(origen.getIdCategoria(), "ACTIVO")) {
            jornadasCategoria.put(jornada.getId(), jornada);
        }
        Map<UUID, long[]> programacion = new HashMap<>();
        for (Partido partido : partidos.findByIdCategoriaAndEstadoOrderByOrdenAsc(origen.getIdCategoria(), "ACTIVO")) {
            if (partido.getIdCruce() == null) {
                continue;
            }
            Jornada jornada = jornadasCategoria.get(partido.getIdJornada());
            long numeroJornada = jornada == null ? Integer.MAX_VALUE : jornada.getNumero();
            long[] clave = {numeroJornada, partido.getOrden()};
            long[] actual = programacion.get(partido.getIdCruce());
            if (actual == null || clave[0] < actual[0] || (clave[0] == actual[0] && clave[1] < actual[1])) {
                programacion.put(partido.getIdCruce(), clave);
            }
        }
        jugados.sort(Comparator
                .comparingLong((Cruce cruce) -> programacion.containsKey(cruce.getId())
                        ? programacion.get(cruce.getId())[0] : Long.MAX_VALUE)
                .thenComparingLong(cruce -> programacion.containsKey(cruce.getId())
                        ? programacion.get(cruce.getId())[1] : Long.MAX_VALUE)
                .thenComparingInt(Cruce::getOrden));
        for (int indice = 0; indice < jugados.size(); indice++) {
            if (jugados.get(indice).getId().equals(origen.getId())) {
                return indice + 1;
            }
        }
        return origen.getOrden();
    }
}
