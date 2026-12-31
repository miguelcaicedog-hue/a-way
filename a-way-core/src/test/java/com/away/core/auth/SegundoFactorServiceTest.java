package com.away.core.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SegundoFactorServiceTest {

    private SegundoFactorRepository factores;
    private CodigoRespaldoSegundoFactorRepository respaldos;
    private AppUserRepository users;
    private SegundoFactorService service;
    private AppUser user;
    private final List<SegundoFactor> filas = new ArrayList<SegundoFactor>();
    private final List<CodigoRespaldoSegundoFactor> codigos = new ArrayList<CodigoRespaldoSegundoFactor>();

    @BeforeEach
    void preparar() {
        factores = mock(SegundoFactorRepository.class);
        respaldos = mock(CodigoRespaldoSegundoFactorRepository.class);
        users = mock(AppUserRepository.class);
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        OlvideClaveService olvide = mock(OlvideClaveService.class);
        service = new SegundoFactorService(factores, respaldos, users, encoder, olvide, "llave-de-prueba-away");

        user = new AppUser();
        user.setId(UUID.fromString("22222222-2222-2222-2222-222222222221"));
        user.setUsername("master");
        user.setPasswordHash(encoder.encode("clave-master"));
        user.setEstado("ACTIVO");
        user.setDisplayName("Master");

        when(users.findWithMembershipsByUsername("master")).thenReturn(Optional.of(user));
        when(users.findById(user.getId())).thenReturn(Optional.of(user));
        when(factores.findByIdUsuario(user.getId())).thenAnswer(invocation -> filas.stream().findFirst());
        when(factores.save(any(SegundoFactor.class))).thenAnswer(invocation -> {
            SegundoFactor factor = invocation.getArgument(0);
            filas.removeIf(actual -> actual.getId().equals(factor.getId()));
            filas.add(factor);
            return factor;
        });
        when(respaldos.save(any(CodigoRespaldoSegundoFactor.class))).thenAnswer(invocation -> {
            CodigoRespaldoSegundoFactor codigo = invocation.getArgument(0);
            codigos.removeIf(actual -> actual.getId().equals(codigo.getId()));
            codigos.add(codigo);
            return codigo;
        });
        when(respaldos.findByIdSegundoFactorAndEstadoAndUsadoFalse(any(UUID.class), any(String.class)))
                .thenAnswer(invocation -> {
                    UUID id = invocation.getArgument(0);
                    String estado = invocation.getArgument(1);
                    List<CodigoRespaldoSegundoFactor> vigentes = new ArrayList<CodigoRespaldoSegundoFactor>();
                    for (CodigoRespaldoSegundoFactor codigo : codigos) {
                        if (id.equals(codigo.getIdSegundoFactor())
                                && estado.equals(codigo.getEstado())
                                && !codigo.isUsado()) {
                            vigentes.add(codigo);
                        }
                    }
                    return vigentes;
                });
        when(respaldos.findByIdSegundoFactorAndEstado(any(UUID.class), any(String.class)))
                .thenAnswer(invocation -> {
                    UUID id = invocation.getArgument(0);
                    String estado = invocation.getArgument(1);
                    List<CodigoRespaldoSegundoFactor> actuales = new ArrayList<CodigoRespaldoSegundoFactor>();
                    for (CodigoRespaldoSegundoFactor codigo : codigos) {
                        if (id.equals(codigo.getIdSegundoFactor()) && estado.equals(codigo.getEstado())) {
                            actuales.add(codigo);
                        }
                    }
                    return actuales;
                });
    }

    @Test
    void altaConfirmaYEntregaOchoCodigos() {
        SegundoFactorViews.InicioView inicio = service.iniciar("master");
        assertNotNull(inicio.getSecreto());
        assertTrue(inicio.getUri().contains("otpauth://totp/A-WAY:master"));
        assertTrue(service.estado("master").isPendiente());
        assertFalse(service.estado("master").isActivo());

        String codigo = Totp.codigo(inicio.getSecreto(), Instant.now().getEpochSecond());
        SegundoFactorViews.CodigosView confirmado = service.confirmar("master", codigo);
        assertEquals(8, confirmado.getCodigos().size());
        assertTrue(service.estaActivo(user));
        assertTrue(service.estado("master").isActivo());
        assertFalse(service.estado("master").isPendiente());
        assertEquals(1, filas.size());
        assertNotNull(filas.get(0).getSecretoCifrado());
        assertNull(filas.get(0).getSecretoPendiente());
    }

    @Test
    void reactivarReusaLaMismaFila() {
        List<String> claros = altaActiva();
        service.desactivar("master", "clave-master", claros.get(0));
        assertFalse(service.estaActivo(user));
        UUID id = filas.get(0).getId();

        SegundoFactorViews.InicioView inicio = service.iniciar("master");
        String codigo = Totp.codigo(inicio.getSecreto(), Instant.now().getEpochSecond());
        service.confirmar("master", codigo);
        assertEquals(1, filas.size());
        assertEquals(id, filas.get(0).getId());
        assertTrue(service.estaActivo(user));
    }

    @Test
    void codigoDeRespaldoSirveUnaSolaVez() {
        List<String> claros = altaActiva();
        MockHttpServletRequest request = new MockHttpServletRequest();
        service.iniciarPendiente(request, user, false);
        assertNull(request.getSession().getAttribute("SPRING_SECURITY_CONTEXT"));

        AppUser autenticado = service.completarPendiente(request, claros.get(0));
        assertEquals("master", autenticado.getUsername());

        service.iniciarPendiente(request, user, true);
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.completarPendiente(request, claros.get(0)));
        assertEquals(401, error.getStatus().value());
    }

    @Test
    void cincoFallosInvalidanElDesafio() {
        altaActiva();
        MockHttpServletRequest request = new MockHttpServletRequest();
        service.iniciarPendiente(request, user, false);
        for (int i = 0; i < 4; i++) {
            ResponseStatusException error = assertThrows(ResponseStatusException.class,
                    () -> service.completarPendiente(request, "000000"));
            assertEquals("Código incorrecto", error.getReason());
        }
        ResponseStatusException bloqueo = assertThrows(ResponseStatusException.class,
                () -> service.completarPendiente(request, "000000"));
        assertEquals("Demasiados intentos. Vuelve a ingresar usuario y clave", bloqueo.getReason());
        assertNull(service.desafioVigente(request));
    }

    @Test
    void masterDesactivaSinClaveNiCodigo() {
        altaActiva();
        service.desactivarPorMaster(user.getId(), "master");
        assertFalse(service.estaActivo(user));
        assertFalse(filas.get(0).isActivo());
        assertNull(filas.get(0).getSecretoCifrado());
        assertTrue(codigos.stream().allMatch(codigo -> "INACTIVO".equals(codigo.getEstado())));
    }

    @Test
    void masterNoDesactivaSiNoEstaActivo() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.desactivarPorMaster(user.getId(), "master"));
        assertEquals(400, error.getStatus().value());
        assertEquals("El segundo factor no está activo", error.getReason());
    }

    @Test
    void desafioGuardaIngresoTemporal() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        service.iniciarPendiente(request, user, true);
        SegundoFactorService.Desafio desafio = service.desafioVigente(request);
        assertNotNull(desafio);
        assertTrue(desafio.isIngresoTemporal());
        assertEquals("master", desafio.getUsername());
        service.cancelarPendiente(request);
        assertNull(service.desafioVigente(request));
    }

    private List<String> altaActiva() {
        SegundoFactorViews.InicioView inicio = service.iniciar("master");
        String codigo = Totp.codigo(inicio.getSecreto(), Instant.now().getEpochSecond());
        return service.confirmar("master", codigo).getCodigos();
    }
}
