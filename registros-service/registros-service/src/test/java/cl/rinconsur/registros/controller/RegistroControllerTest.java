package cl.rinconsur.registros.controller;

import cl.rinconsur.registros.dto.RegistroRequest;
import cl.rinconsur.registros.model.Registro;
import cl.rinconsur.registros.model.Turno;
import cl.rinconsur.registros.service.RegistroService;
import cl.rinconsur.registros.service.TurnoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegistroControllerTest {

    private RegistroService service;
    private TurnoService turnoService;
    private RegistroController controller;
    private RegistroRequest request;
    private Registro registro;
    private Turno turno;
    private Jwt jwt;

    private final String correo = "observador@rinconsur.cl";
    private final LocalDate fecha = LocalDate.of(2026, 12, 6);

    @BeforeEach
    void configurar() {
        service = mock(RegistroService.class);
        turnoService = mock(TurnoService.class);
        controller = new RegistroController(service, turnoService);
        request = mock(RegistroRequest.class);
        jwt = mock(Jwt.class);

        registro = new Registro();
        turno = new Turno();

        turno.setAcceso("A1");
        registro.setAcceso("A1");
        registro.setObservador(correo);

        when(jwt.getSubject()).thenReturn(correo);
        when(request.clasificacion()).thenReturn("Visita");
        when(request.rangoEtario()).thenReturn("Joven");
        when(request.tipoCompania()).thenReturn("Solo");
        when(request.comprasOtraTienda()).thenReturn(false);
    }

    @Test
    void guardarRegistroCorrectamente() {
        when(turnoService.obtenerTurnoActual(correo))
            .thenReturn(turno);

        when(service.guardarRegistro(any(Registro.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        ResponseEntity<Registro> respuesta =
            controller.guardar(request, jwt);

        assertEquals(HttpStatus.CREATED, respuesta.getStatusCode());
        assertNotNull(respuesta.getBody());
        assertEquals("A1", respuesta.getBody().getAcceso());
        assertEquals(correo, respuesta.getBody().getObservador());
        assertEquals("Visita", respuesta.getBody().getClasificacion());
        assertEquals("Joven", respuesta.getBody().getRangoEtario());
        assertEquals("Solo", respuesta.getBody().getTipoCompania());

        verify(service).guardarRegistro(any(Registro.class));
    }

    @Test
    void impedirRegistroSinTurno() {
        when(turnoService.obtenerTurnoActual(correo))
            .thenThrow(new ResponseStatusException(
                HttpStatus.FORBIDDEN
            ));

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> controller.guardar(request, jwt)
        );

        assertEquals(
            HttpStatus.FORBIDDEN,
            excepcion.getStatusCode()
        );

        verify(service, never()).guardarRegistro(any(Registro.class));
    }

    @Test
    void listarRegistrosCorrectamente() {
        when(service.listarRegistros())
            .thenReturn(List.of(registro));

        List<Registro> resultado = controller.listar();

        assertEquals(1, resultado.size());
        assertSame(registro, resultado.get(0));

        verify(service).listarRegistros();
    }

    @Test
    void listarRegistrosVacios() {
        when(service.listarRegistros())
            .thenReturn(List.of());

        assertTrue(controller.listar().isEmpty());
    }

    @Test
    void listarMisRegistros() {
        when(service.buscarPorObservador(correo))
            .thenReturn(List.of(registro));

        List<Registro> resultado =
            controller.listarMisRegistros(jwt);

        assertEquals(1, resultado.size());
        assertSame(registro, resultado.get(0));

        verify(service).buscarPorObservador(correo);
    }

    @Test
    void buscarRegistroPorId() {
        when(service.buscarPorId(1L))
            .thenReturn(Optional.of(registro));

        ResponseEntity<Registro> respuesta =
            controller.buscarPorId(1L);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertSame(registro, respuesta.getBody());
    }

    @Test
    void buscarRegistroInexistente() {
        when(service.buscarPorId(99L))
            .thenReturn(Optional.empty());

        ResponseEntity<Registro> respuesta =
            controller.buscarPorId(99L);

        assertEquals(
            HttpStatus.NOT_FOUND,
            respuesta.getStatusCode()
        );

        assertNull(respuesta.getBody());
    }

    @Test
    void buscarRegistrosPorObservador() {
        when(service.buscarPorObservador(correo))
            .thenReturn(List.of(registro));

        List<Registro> resultado =
            controller.buscarPorObservador(correo);

        assertEquals(1, resultado.size());
        assertSame(registro, resultado.get(0));

        verify(service).buscarPorObservador(correo);
    }

    @Test
    void buscarRegistrosPorFecha() {
        when(service.buscarPorFecha(fecha))
            .thenReturn(List.of(registro));

        List<Registro> resultado =
            controller.buscarPorFecha(fecha);

        assertEquals(1, resultado.size());
        assertSame(registro, resultado.get(0));

        verify(service).buscarPorFecha(fecha);
    }

    @Test
    void buscarRegistrosPorAcceso() {
        when(service.buscarPorAcceso("A1"))
            .thenReturn(List.of(registro));

        List<Registro> resultado =
            controller.buscarPorAcceso("A1");

        assertEquals(1, resultado.size());
        assertSame(registro, resultado.get(0));

        verify(service).buscarPorAcceso("A1");
    }

    @Test
    void filtrarRegistrosPorObservadorYFecha() {
        when(service.buscarPorObservadorYFecha(correo, fecha))
            .thenReturn(List.of(registro));

        List<Registro> resultado =
            controller.filtrar(correo, fecha);

        assertEquals(1, resultado.size());
        assertSame(registro, resultado.get(0));

        verify(service).buscarPorObservadorYFecha(correo, fecha);
    }

    @Test
    void filtrarRegistrosSinResultados() {
        when(service.buscarPorObservadorYFecha(correo, fecha))
            .thenReturn(List.of());

        assertTrue(controller.filtrar(correo, fecha).isEmpty());
    }
}