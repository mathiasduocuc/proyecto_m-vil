package cl.rinconsur.registros.controller;

import cl.rinconsur.registros.dto.TurnoRequest;
import cl.rinconsur.registros.model.Turno;
import cl.rinconsur.registros.service.TurnoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TurnoControllerTest {

    private TurnoService service;
    private TurnoController controller;
    private TurnoRequest request;
    private Turno turno;
    private Jwt jwt;

    private final String correo = "observador@rinconsur.cl";

    @BeforeEach
    void configurar() {
        service = mock(TurnoService.class);
        controller = new TurnoController(service);
        request = mock(TurnoRequest.class);
        jwt = mock(Jwt.class);
        turno = new Turno();

        turno.setCorreoObservador(correo);
        turno.setAcceso("A1");
        turno.setActivo(true);

        when(jwt.getSubject()).thenReturn(correo);
    }

    @Test
    void asignarTurnoCorrectamente() {
        when(service.asignarTurno(request))
            .thenReturn(turno);

        Turno resultado = controller.asignarTurno(request);

        assertNotNull(resultado);
        assertSame(turno, resultado);
        assertEquals("A1", resultado.getAcceso());
        assertEquals(correo, resultado.getCorreoObservador());

        verify(service).asignarTurno(request);
    }

    @Test
    void rechazarAsignacionIncorrecta() {
        when(service.asignarTurno(request))
            .thenThrow(new ResponseStatusException(
                HttpStatus.BAD_REQUEST
            ));

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> controller.asignarTurno(request)
        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            excepcion.getStatusCode()
        );
    }

    @Test
    void rechazarTurnoSuperpuesto() {
        when(service.asignarTurno(request))
            .thenThrow(new ResponseStatusException(
                HttpStatus.CONFLICT
            ));

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> controller.asignarTurno(request)
        );

        assertEquals(
            HttpStatus.CONFLICT,
            excepcion.getStatusCode()
        );
    }

    @Test
    void listarTurnosCorrectamente() {
        when(service.listarTurnos())
            .thenReturn(List.of(turno));

        List<Turno> resultado = controller.listarTurnos();

        assertEquals(1, resultado.size());
        assertSame(turno, resultado.get(0));

        verify(service).listarTurnos();
    }

    @Test
    void listarTurnosVacios() {
        when(service.listarTurnos())
            .thenReturn(List.of());

        assertTrue(controller.listarTurnos().isEmpty());
    }

    @Test
    void listarMisTurnosCorrectamente() {
        when(service.listarMisTurnos(correo))
            .thenReturn(List.of(turno));

        List<Turno> resultado =
            controller.listarMisTurnos(jwt);

        assertEquals(1, resultado.size());
        assertSame(turno, resultado.get(0));

        verify(service).listarMisTurnos(correo);
    }

    @Test
    void listarMisTurnosVacios() {
        when(service.listarMisTurnos(correo))
            .thenReturn(List.of());

        assertTrue(controller.listarMisTurnos(jwt).isEmpty());
    }

    @Test
    void obtenerTurnoActualCorrectamente() {
        when(service.obtenerTurnoActual(correo))
            .thenReturn(turno);

        Turno resultado = controller.obtenerTurnoActual(jwt);

        assertNotNull(resultado);
        assertSame(turno, resultado);
        assertEquals("A1", resultado.getAcceso());

        verify(service).obtenerTurnoActual(correo);
    }

    @Test
    void rechazarObservadorSinTurnoVigente() {
        when(service.obtenerTurnoActual(correo))
            .thenThrow(new ResponseStatusException(
                HttpStatus.FORBIDDEN
            ));

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> controller.obtenerTurnoActual(jwt)
        );

        assertEquals(
            HttpStatus.FORBIDDEN,
            excepcion.getStatusCode()
        );
    }

    @Test
    void deshabilitarTurnoCorrectamente() {
        turno.setActivo(false);

        when(service.deshabilitarTurno(1L))
            .thenReturn(turno);

        Turno resultado = controller.deshabilitarTurno(1L);

        assertSame(turno, resultado);

        verify(service).deshabilitarTurno(1L);
    }

    @Test
    void deshabilitarTurnoInexistente() {
        when(service.deshabilitarTurno(99L))
            .thenThrow(new ResponseStatusException(
                HttpStatus.NOT_FOUND
            ));

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> controller.deshabilitarTurno(99L)
        );

        assertEquals(
            HttpStatus.NOT_FOUND,
            excepcion.getStatusCode()
        );
    }
}