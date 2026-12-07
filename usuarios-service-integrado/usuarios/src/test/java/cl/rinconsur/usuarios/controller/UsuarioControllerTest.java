package cl.rinconsur.usuarios.controller;

import cl.rinconsur.usuarios.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioControllerTest {

    @Test
    void listarUsuariosCorrectamente() {
        UsuarioService service = mock(UsuarioService.class);
        Jwt jwt = mock(Jwt.class);
        UsuarioController controller = new UsuarioController(service);

        when(jwt.getTokenValue()).thenReturn("token-prueba");
        when(service.listarUsuarios("token-prueba"))
            .thenReturn(List.of());

        assertTrue(controller.listarUsuarios(jwt).isEmpty());

        verify(service).listarUsuarios("token-prueba");
    }
}