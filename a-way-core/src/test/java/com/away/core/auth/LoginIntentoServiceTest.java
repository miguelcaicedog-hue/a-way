package com.away.core.auth;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LoginIntentoServiceTest {

    @Test
    void bloqueaAlQuintoFalloYSeLimpiaConExito() {
        LoginIntentoService service = new LoginIntentoService();
        for (int i = 0; i < 4; i++) {
            service.registrarFallo("127.0.0.1", "Admin");
            service.exigirDisponible("127.0.0.1", "admin");
        }
        service.registrarFallo("127.0.0.1", "admin");
        ResponseStatusException bloqueo = assertThrows(ResponseStatusException.class,
                () -> service.exigirDisponible("127.0.0.1", "ADMIN"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, bloqueo.getStatus());
        assertEquals(LoginIntentoService.MENSAJE_BLOQUEO, bloqueo.getReason());

        service.limpiar("127.0.0.1", "admin");
        service.exigirDisponible("127.0.0.1", "admin");
    }
}
