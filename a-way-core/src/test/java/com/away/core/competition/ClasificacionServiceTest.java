package com.away.core.competition;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClasificacionServiceTest {

    @Test
    void equipoSinRivalEnCuartosPasaASemifinalYSiGanaAvanzaAFinal() {
        TablaService tabla = mock(TablaService.class);
        FaseRepository fases = mock(FaseRepository.class);
        CruceRepository cruces = mock(CruceRepository.class);
        PartidoRepository partidos = mock(PartidoRepository.class);
        JornadaRepository jornadas = mock(JornadaRepository.class);
        GrupoRepository grupos = mock(GrupoRepository.class);
        TeamEntryRepository entradas = mock(TeamEntryRepository.class);

        UUID editionId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        UUID grupoId = UUID.randomUUID();
        LocalDate corte = LocalDate.of(2026, 12, 27);

        Fase faseGrupos = fase(categoryId, 1, "FASE DE GRUPOS");
        Fase cuartos = fase(categoryId, 2, "CUARTOS DE FINAL");
        Fase semifinal = fase(categoryId, 3, "SEMIFINAL");
        Fase finalFase = fase(categoryId, 4, "FINAL");

        Grupo grupo = new Grupo();
        grupo.setId(grupoId);
        grupo.setNombre("GRUPO A");

        Cruce c1 = cruceGrupo(cuartos.getId(), categoryId, 1, grupoId, 1, null, null);
        Cruce c2 = cruceGrupo(cuartos.getId(), categoryId, 2, grupoId, 4, grupoId, 5);
        Cruce c3 = cruceGrupo(cuartos.getId(), categoryId, 3, grupoId, 2, null, null);
        Cruce c4 = cruceGrupo(cuartos.getId(), categoryId, 4, grupoId, 3, grupoId, 6);
        Cruce s1 = cruceOrigen(semifinal.getId(), categoryId, 1, c1.getId(), c2.getId());
        Cruce s2 = cruceOrigen(semifinal.getId(), categoryId, 2, c3.getId(), c4.getId());
        Cruce fin = cruceOrigen(finalFase.getId(), categoryId, 1, s1.getId(), s2.getId());

        Jornada jGrupos = jornada(faseGrupos.getId(), 1, "FECHA 1", corte.minusDays(10), "CERRADA");
        Jornada jCuartos = jornada(cuartos.getId(), 2, "CUARTOS DE FINAL", corte.minusDays(5), "ABIERTA");
        Jornada jSemi = jornada(semifinal.getId(), 3, "SEMIFINAL", corte.minusDays(1), "ABIERTA");

        Partido pC2 = partido(c2.getId(), jCuartos.getId(), corte.minusDays(5), 3, 9);
        Partido pC4 = partido(c4.getId(), jCuartos.getId(), corte.minusDays(5), 3, 0);
        Partido pS1 = partido(s1.getId(), jSemi.getId(), corte.minusDays(1), 6, 2);
        Partido pS2 = partido(s2.getId(), jSemi.getId(), corte.minusDays(1), 3, 2);

        List<TablaViews.FilaView> filas = List.of(
                fila(1, "RINCONCITO SPORT"),
                fila(2, "RIVER PLATE CHONGON"),
                fila(3, "ELEGANTES FC"),
                fila(4, "CLUB DEPORTIVO SABRI PARTS"),
                fila(5, "LOS FENIX DE VG4"),
                fila(6, "ATLETICO CLUB OLIMPO")
        );
        TablaViews.GrupoView grupoView = new TablaViews.GrupoView(grupoId, "GRUPO A", filas);
        when(tabla.listar(eq(editionId), eq(categoryId), any())).thenReturn(new TablaViews.TablaView(corte, List.of(grupoView)));
        when(fases.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO"))
                .thenReturn(List.of(faseGrupos, cuartos, semifinal, finalFase));
        when(grupos.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO"))
                .thenReturn(List.of(grupo));
        when(jornadas.findByIdCategoriaAndEstadoOrderByNumeroAsc(categoryId, "ACTIVO"))
                .thenReturn(List.of(jGrupos, jCuartos, jSemi));
        when(cruces.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO"))
                .thenReturn(List.of(c1, c2, c3, c4, s1, s2, fin));
        when(partidos.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO"))
                .thenReturn(List.of(pC2, pC4, pS1, pS2));

        ClasificacionService service = new ClasificacionService(tabla, fases, cruces, partidos, jornadas, grupos, entradas);
        ClasificacionViews.CuadroView cuadro = service.cuadro(editionId, categoryId, corte);

        ClasificacionViews.LlaveView llaveS1 = buscarLlave(cuadro, s1.getId());
        assertEquals("RINCONCITO SPORT", llaveS1.getLocal());
        assertTrue(llaveS1.isLocalEquipo());
        assertEquals("LOS FENIX DE VG4", llaveS1.getVisita());
        assertEquals(6, llaveS1.getGolesLocal());
        assertEquals(2, llaveS1.getGolesVisita());

        ClasificacionViews.LlaveView llaveS2 = buscarLlave(cuadro, s2.getId());
        assertEquals("RIVER PLATE CHONGON", llaveS2.getLocal());
        assertEquals("ELEGANTES FC", llaveS2.getVisita());
        assertEquals(3, llaveS2.getGolesLocal());
        assertEquals(2, llaveS2.getGolesVisita());

        ClasificacionViews.LlaveView llaveFinal = buscarLlave(cuadro, fin.getId());
        assertEquals("RINCONCITO SPORT", llaveFinal.getLocal());
        assertEquals("RIVER PLATE CHONGON", llaveFinal.getVisita());

        Map<UUID, String[]> nombres = service.nombresPorCruce(editionId, categoryId);
        assertEquals("RINCONCITO SPORT", nombres.get(s1.getId())[0]);
        assertEquals("LOS FENIX DE VG4", nombres.get(s1.getId())[1]);
        assertEquals("RINCONCITO SPORT", nombres.get(fin.getId())[0]);
        assertEquals("RIVER PLATE CHONGON", nombres.get(fin.getId())[1]);
    }

    @Test
    void ramaOrigenCompletamenteVaciaPermitePaseDirectoEnRondaPosterior() {
        TablaService tabla = mock(TablaService.class);
        FaseRepository fases = mock(FaseRepository.class);
        CruceRepository cruces = mock(CruceRepository.class);
        PartidoRepository partidos = mock(PartidoRepository.class);
        JornadaRepository jornadas = mock(JornadaRepository.class);
        GrupoRepository grupos = mock(GrupoRepository.class);
        TeamEntryRepository entradas = mock(TeamEntryRepository.class);

        UUID editionId = UUID.randomUUID();
        UUID categoryId = UUID.randomUUID();
        UUID grupoId = UUID.randomUUID();
        LocalDate corte = LocalDate.of(2026, 12, 27);

        Fase faseGrupos = fase(categoryId, 1, "FASE DE GRUPOS");
        Fase cuartos = fase(categoryId, 2, "CUARTOS DE FINAL");
        Fase semifinal = fase(categoryId, 3, "SEMIFINAL");
        Fase finalFase = fase(categoryId, 4, "FINAL");

        Grupo grupo = new Grupo();
        grupo.setId(grupoId);
        grupo.setNombre("GRUPO A");

        Cruce c1 = cruceGrupo(cuartos.getId(), categoryId, 1, grupoId, 1, null, null);
        Cruce c2Vacio = cruceGrupo(cuartos.getId(), categoryId, 2, null, null, null, null);
        Cruce c3 = cruceGrupo(cuartos.getId(), categoryId, 3, grupoId, 2, grupoId, 3);
        Cruce c4Vacio = cruceGrupo(cuartos.getId(), categoryId, 4, null, null, null, null);
        Cruce s1 = cruceOrigen(semifinal.getId(), categoryId, 1, c1.getId(), c2Vacio.getId());
        Cruce s2 = cruceOrigen(semifinal.getId(), categoryId, 2, c3.getId(), c4Vacio.getId());
        Cruce fin = cruceOrigen(finalFase.getId(), categoryId, 1, s1.getId(), s2.getId());

        List<TablaViews.FilaView> filas = List.of(
                fila(1, "RINCONCITO SPORT"),
                fila(2, "RIVER PLATE CHONGON"),
                fila(3, "ELEGANTES FC")
        );
        TablaViews.GrupoView grupoView = new TablaViews.GrupoView(grupoId, "GRUPO A", filas);
        when(tabla.listar(eq(editionId), eq(categoryId), any())).thenReturn(new TablaViews.TablaView(corte, List.of(grupoView)));
        when(fases.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO"))
                .thenReturn(List.of(faseGrupos, cuartos, semifinal, finalFase));
        when(grupos.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO"))
                .thenReturn(List.of(grupo));
        when(jornadas.findByIdCategoriaAndEstadoOrderByNumeroAsc(categoryId, "ACTIVO"))
                .thenReturn(List.of());
        when(cruces.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO"))
                .thenReturn(List.of(c1, c2Vacio, c3, c4Vacio, s1, s2, fin));
        when(partidos.findByIdCategoriaAndEstadoOrderByOrdenAsc(categoryId, "ACTIVO"))
                .thenReturn(List.of());

        ClasificacionService service = new ClasificacionService(tabla, fases, cruces, partidos, jornadas, grupos, entradas);
        ClasificacionViews.CuadroView cuadro = service.cuadro(editionId, categoryId, corte);

        ClasificacionViews.LlaveView llaveS1 = buscarLlave(cuadro, s1.getId());
        assertEquals("RINCONCITO SPORT", llaveS1.getLocal());
        assertTrue(llaveS1.isLocalConfigurado());
        assertFalse(llaveS1.isVisitaConfigurado());

        ClasificacionViews.LlaveView llaveFinal = buscarLlave(cuadro, fin.getId());
        assertEquals("RINCONCITO SPORT", llaveFinal.getLocal());
        assertNull(llaveFinal.getVisita());
    }

    private static Fase fase(UUID categoryId, int orden, String nombre) {
        Fase fase = new Fase();
        fase.setId(UUID.randomUUID());
        fase.setIdCategoria(categoryId);
        fase.setOrden(orden);
        fase.setNombre(nombre);
        fase.setModalidad("IDA");
        fase.setEstado("ACTIVO");
        return fase;
    }

    private static Cruce cruceGrupo(UUID faseId, UUID categoryId, int orden,
                                    UUID grupoLocal, Integer posLocal,
                                    UUID grupoVisita, Integer posVisita) {
        Cruce cruce = new Cruce();
        cruce.setId(UUID.randomUUID());
        cruce.setIdFase(faseId);
        cruce.setIdCategoria(categoryId);
        cruce.setOrden(orden);
        cruce.setIdGrupoLocal(grupoLocal);
        cruce.setPosicionLocal(posLocal);
        cruce.setIdGrupoVisita(grupoVisita);
        cruce.setPosicionVisita(posVisita);
        cruce.setEstado("ACTIVO");
        return cruce;
    }

    private static Cruce cruceOrigen(UUID faseId, UUID categoryId, int orden, UUID origenLocal, UUID origenVisita) {
        Cruce cruce = new Cruce();
        cruce.setId(UUID.randomUUID());
        cruce.setIdFase(faseId);
        cruce.setIdCategoria(categoryId);
        cruce.setOrden(orden);
        cruce.setIdCruceOrigenLocal(origenLocal);
        cruce.setIdCruceOrigenVisita(origenVisita);
        cruce.setEstado("ACTIVO");
        return cruce;
    }

    private static Jornada jornada(UUID faseId, int numero, String nombre, LocalDate fecha, String cierre) {
        Jornada jornada = new Jornada();
        jornada.setId(UUID.randomUUID());
        jornada.setIdFase(faseId);
        jornada.setNumero(numero);
        jornada.setNombre(nombre);
        jornada.setFecha(fecha);
        jornada.setEstadoCierre(cierre);
        jornada.setEstado("ACTIVO");
        return jornada;
    }

    private static Partido partido(UUID cruceId, UUID jornadaId, LocalDate fecha, int golesLocal, int golesVisita) {
        Partido partido = new Partido();
        partido.setId(UUID.randomUUID());
        partido.setIdCruce(cruceId);
        partido.setIdJornada(jornadaId);
        partido.setFecha(fecha);
        partido.setGolesLocal(golesLocal);
        partido.setGolesVisita(golesVisita);
        partido.setEstado("ACTIVO");
        return partido;
    }

    private static TablaViews.FilaView fila(int posicion, String equipo) {
        return new TablaViews.FilaView(posicion, UUID.randomUUID(), equipo,
                0, 0, 0, 0, 0, 0, 0, 0);
    }

    private static ClasificacionViews.LlaveView buscarLlave(ClasificacionViews.CuadroView cuadro, UUID id) {
        for (ClasificacionViews.RondaView ronda : cuadro.getRondas()) {
            for (ClasificacionViews.LlaveView llave : ronda.getLlaves()) {
                if (id.toString().equals(llave.getId())) {
                    return llave;
                }
            }
        }
        throw new AssertionError("No se encontró la llave " + id);
    }
}
