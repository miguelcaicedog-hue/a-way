package com.away.core.auth;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClaveServiceTest {

    private AppUserRepository users;
    private PasswordEncoder passwords;
    private ClaveService service;

    @BeforeEach
    void preparar() {
        users = mock(AppUserRepository.class);
        passwords = mock(PasswordEncoder.class);
        service = new ClaveService(mock(PoliticaClaveRepository.class), users, passwords);
        AppUser user = new AppUser();
        user.setUsername("master");
        user.setPasswordHash("hash");
        when(users.findWithMembershipsByUsername("master")).thenReturn(Optional.of(user));
        when(passwords.matches("correcta", "hash")).thenReturn(true);
        when(passwords.matches("mala", "hash")).thenReturn(false);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("master", "n/a"));
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void claveCorrectaPasa() {
        assertDoesNotThrow(() -> service.exigirActual("correcta"));
    }

    @Test
    void claveIncorrectaSeRechaza() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.exigirActual("mala"));
        assertEquals(400, error.getStatus().value());
        assertEquals("La clave actual no es correcta", error.getReason());
    }
}
