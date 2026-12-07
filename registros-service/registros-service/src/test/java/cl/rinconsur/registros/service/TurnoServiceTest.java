package cl.rinconsur.registros.service;

import cl.rinconsur.registros.dto.TurnoRequest;
import cl.rinconsur.registros.model.Turno;
import cl.rinconsur.registros.repository.TurnoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TurnoServiceTest {

    private TurnoRepository repository;
    private TurnoService service;
    private TurnoRequest request;
    private Turno turno;

    private final String correo = "observador@rinconsur.cl";
    private final ZoneId zona = ZoneId.of("America/Santiago");
    private LocalDate fecha;
    private final LocalTime inicio = LocalTime.of(8, 0);
    private final LocalTime fin = LocalTime.of(18, 0);

    @BeforeEach
    void configurar() {
        repository = mock(TurnoRepository.class);
        service = new TurnoService(repository);
        request = mock(TurnoRequest.class);
        turno = new Turno();

        fecha = LocalDate.now(zona).plusDays(1);

        when(request.correoObservador()).thenReturn(correo);
        when(request.acceso()).thenReturn("A1");
        when(request.fecha()).thenReturn(fecha);
        when(request.horaInicio()).thenReturn(inicio);
        when(request.horaFin()).thenReturn(fin);

        turno.setCorreoObservador(correo);
        turno.setAcceso("A1");
        turno.setFecha(fecha);
        turno.setHoraInicio(inicio);
        turno.setHoraFin(fin);
        turno.setActivo(true);
    }

    @Test
    void asignarTurnoCorrectamente() {
        when(repository.save(any(Turno.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        Turno resultado = service.asignarTurno(request);

        assertNotNull(resultado);
        assertEquals(correo, resultado.getCorreoObservador());
        assertEquals("A1", resultado.getAcceso());
        assertEquals(fecha, resultado.getFecha());
        assertEquals(inicio, resultado.getHoraInicio());
        assertEquals(fin, resultado.getHoraFin());

        verify(repository).save(any(Turno.class));
    }

    @Test
    void normalizarCorreoObservador() {
        when(request.correoObservador())
            .thenReturn(" OBSERVADOR@RINCONSUR.CL ");

        when(repository.save(any(Turno.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        Turno resultado = service.asignarTurno(request);

        assertEquals(correo, resultado.getCorreoObservador());
    }

    @Test
    void rechazarHorarioIncorrecto() {
        when(request.horaInicio())
            .thenReturn(LocalTime.of(19, 0));

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.asignarTurno(request)
        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            excepcion.getStatusCode()
        );

        verify(repository, never()).save(any(Turno.class));
    }

    @Test
    void rechazarHorasIguales() {
        when(request.horaInicio()).thenReturn(inicio);
        when(request.horaFin()).thenReturn(inicio);

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.asignarTurno(request)
        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            excepcion.getStatusCode()
        );
    }

    @Test
    void rechazarTurnoPasado() {
        when(request.fecha())
            .thenReturn(LocalDate.now(zona).minusDays(1));

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.asignarTurno(request)
        );

        assertEquals(
            HttpStatus.BAD_REQUEST,
            excepcion.getStatusCode()
        );

        assertEquals(
            "No se pueden asignar turnos pasados",
            excepcion.getReason()
        );

        verify(repository, never()).save(any(Turno.class));
    }

    @Test
    void rechazarTurnoSuperpuesto() {
        when(repository
            .existsByCorreoObservadorAndFechaAndActivoTrueAndHoraInicioLessThanAndHoraFinGreaterThan(
                correo, fecha, fin, inicio
            ))
            .thenReturn(true);

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.asignarTurno(request)
        );

        assertEquals(
            HttpStatus.CONFLICT,
            excepcion.getStatusCode()
        );

        verify(repository, never()).save(any(Turno.class));
    }

    @Test
    void listarTurnosCorrectamente() {
        when(repository.findAllByOrderByFechaDescHoraInicioAsc())
            .thenReturn(List.of(turno));

        List<Turno> resultado = service.listarTurnos();

        assertEquals(1, resultado.size());
        assertEquals(turno, resultado.get(0));
    }

    @Test
    void listarTurnosVacios() {
        when(repository.findAllByOrderByFechaDescHoraInicioAsc())
            .thenReturn(List.of());

        assertTrue(service.listarTurnos().isEmpty());
    }

    @Test
    void listarMisTurnos() {
        when(repository
            .findByCorreoObservadorOrderByFechaDescHoraInicioAsc(correo))
            .thenReturn(List.of(turno));

        List<Turno> resultado =
            service.listarMisTurnos(" OBSERVADOR@RINCONSUR.CL ");

        assertEquals(1, resultado.size());
        assertEquals(turno, resultado.get(0));

        verify(repository)
            .findByCorreoObservadorOrderByFechaDescHoraInicioAsc(correo);
    }

    @Test
    void deshabilitarTurnoCorrectamente() {
        Turno turnoMock = mock(Turno.class);

        when(repository.findById(1L))
            .thenReturn(Optional.of(turnoMock));

        when(repository.save(turnoMock))
            .thenReturn(turnoMock);

        Turno resultado = service.deshabilitarTurno(1L);

        assertSame(turnoMock, resultado);

        verify(turnoMock).setActivo(false);
        verify(repository).save(turnoMock);
    }

    @Test
    void deshabilitarTurnoInexistente() {
        when(repository.findById(99L))
            .thenReturn(Optional.empty());

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.deshabilitarTurno(99L)
        );

        assertEquals(
            HttpStatus.NOT_FOUND,
            excepcion.getStatusCode()
        );

        verify(repository, never()).save(any(Turno.class));
    }

    @Test
    void obtenerTurnoVigente() {
        turno.setHoraInicio(LocalTime.MIN);
        turno.setHoraFin(LocalTime.MAX);

        when(repository
            .findByCorreoObservadorAndFechaAndActivoTrue(
                eq(correo), any(LocalDate.class)
            ))
            .thenReturn(List.of(turno));

        Turno resultado = service.obtenerTurnoActual(correo);

        assertEquals(turno, resultado);
        assertEquals("A1", resultado.getAcceso());
    }

    @Test
    void rechazarObservadorSinTurnos() {
        when(repository
            .findByCorreoObservadorAndFechaAndActivoTrue(
                eq(correo), any(LocalDate.class)
            ))
            .thenReturn(List.of());

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.obtenerTurnoActual(correo)
        );

        assertEquals(
            HttpStatus.FORBIDDEN,
            excepcion.getStatusCode()
        );

        assertEquals(
            "No tienes un turno vigente",
            excepcion.getReason()
        );
    }

    @Test
    void rechazarTurnoFinalizado() {
        turno.setHoraInicio(LocalTime.MIN);
        turno.setHoraFin(LocalTime.MIN);

        when(repository
            .findByCorreoObservadorAndFechaAndActivoTrue(
                eq(correo), any(LocalDate.class)
            ))
            .thenReturn(List.of(turno));

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.obtenerTurnoActual(correo)
        );

        assertEquals(
            HttpStatus.FORBIDDEN,
            excepcion.getStatusCode()
        );
    }

    @Test
    void rechazarTurnoNoIniciado() {
        turno.setHoraInicio(LocalTime.MAX);
        turno.setHoraFin(LocalTime.MAX);

        when(repository
            .findByCorreoObservadorAndFechaAndActivoTrue(
                eq(correo), any(LocalDate.class)
            ))
            .thenReturn(List.of(turno));

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.obtenerTurnoActual(correo)
        );

        assertEquals(
            HttpStatus.FORBIDDEN,
            excepcion.getStatusCode()
        );
    }
}