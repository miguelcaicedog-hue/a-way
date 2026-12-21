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
     * En la final se usa finalista 1 o finalista 2. En las demás llaves se usa
     * el nombre de la fase de origen y el número del partido programado.
     * Si el cruce de destino no se conoce, se conserva el orden interno del origen.
     */
    @Transactional(readOnly = true)
    public String etiquetaGanador(Cruce origen, Cruce destino, boolean ladoLocalDestino) {
        if (origen == null) {
            return null;
        }
        if (destino == null) {
            return "Ganador " + origen.getOrden();
        }
        Map<UUID, Fase> fasesCategoria = new HashMap<>();
        for (Fase fase : fases.findByIdCategoriaAndEstadoOrderByOrdenAsc(origen.getIdCategoria(), "ACTIVO")) {
            fasesCategoria.put(fase.getId(), fase);
        }
        Fase faseDestino = fasesCategoria.get(destino.getIdFase());
        if (faseDestino != null && esFinal(faseDestino.getNombre())) {
            return "finalista " + (ladoLocalDestino ? 1 : 2);
        }
        Fase faseOrigen = fasesCategoria.get(origen.getIdFase());
        String nombreFase = faseOrigen == null || faseOrigen.getNombre() == null
                ? ""
                : faseOrigen.getNombre().trim().toLowerCase(Locale.forLanguageTag("es"));
        int numero = numeroPartido(origen);
        if (nombreFase.isEmpty()) {
            return "ganador " + numero;
        }
        return "ganador " + nombreFase + " " + numero;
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
        return etiquetaDesdeOrigen(origenId, destino, ladoCruce, 0);
    }

    private String etiquetaDesdeOrigen(UUID origenId, Cruce destino, boolean ladoLocalDestino, int profundidad) {
        if (origenId == null || profundidad > 20) {
            return null;
        }
        Cruce origen = cruces.findById(origenId).orElse(null);
        if (origen == null || !"ACTIVO".equals(origen.getEstado())) {
            return null;
        }
        if (tieneDosParticipantes(origen)) {
            return etiquetaGanador(origen, destino, ladoLocalDestino);
        }
        // Un pase directo transmite el participante de su único lado.
        boolean local = tieneLado(origen, true);
        if (!local && !tieneLado(origen, false)) {
            return null;
        }
        Integer posicion = local ? origen.getPosicionLocal() : origen.getPosicionVisita();
        UUID grupoId = local ? origen.getIdGrupoLocal() : origen.getIdGrupoVisita();
        if (posicion != null && grupoId != null) {
            return null;
        }
        UUID anterior = local ? origen.getIdCruceOrigenLocal() : origen.getIdCruceOrigenVisita();
        return etiquetaDesdeOrigen(anterior, destino, ladoLocalDestino, profundidad + 1);
    }

    private boolean esFinal(String nombre) {
        return nombre != null && "FINAL".equals(nombre.trim().toUpperCase(Locale.ROOT));
    }

    private boolean tieneDosParticipantes(Cruce cruce) {
        return tieneLado(cruce, true) && tieneLado(cruce, false);
    }

    private boolean tieneLado(Cruce cruce, boolean local) {
        if (local) {
            return cruce.getIdCruceOrigenLocal() != null
                    || (cruce.getIdGrupoLocal() != null && cruce.getPosicionLocal() != null);
        }
        return cruce.getIdCruceOrigenVisita() != null
                || (cruce.getIdGrupoVisita() != null && cruce.getPosicionVisita() != null);
    }

    private int numeroPartido(Cruce origen) {
        List<Cruce> jugados = new ArrayList<>();
        for (Cruce cruce : cruces.findByIdFaseAndEstadoOrderByOrdenAsc(origen.getIdFase(), "ACTIVO")) {
            if (tieneDosParticipantes(cruce)) {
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
