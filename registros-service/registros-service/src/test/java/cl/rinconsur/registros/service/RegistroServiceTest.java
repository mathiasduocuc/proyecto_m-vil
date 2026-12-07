package cl.rinconsur.registros.service;

import cl.rinconsur.registros.model.Registro;
import cl.rinconsur.registros.model.Turno;
import cl.rinconsur.registros.repository.RegistroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegistroServiceTest {

    private RegistroRepository repository;
    private TurnoService turnoService;
    private RegistroService service;
    private Registro registro;
    private Turno turno;

    private final String correo = "observador@rinconsur.cl";
    private final LocalDate fecha = LocalDate.of(2026, 12, 6);

    @BeforeEach
    void configurar() {
        repository = mock(RegistroRepository.class);
        turnoService = mock(TurnoService.class);
        service = new RegistroService(repository, turnoService);
        registro = new Registro();
        turno = new Turno();

        registro.setObservador(correo);
        registro.setAcceso("A2");
        turno.setAcceso("A1");
    }

    @Test
    void guardarRegistroCorrectamente() {
        when(turnoService.obtenerTurnoActual(correo))
            .thenReturn(turno);

        when(repository.save(registro))
            .thenReturn(registro);

        Registro resultado = service.guardarRegistro(registro);

        assertNotNull(resultado);
        assertEquals(correo, resultado.getObservador());
        assertEquals("A1", resultado.getAcceso());
        assertNull(resultado.getId());
        assertNotNull(resultado.getFecha());
        assertNotNull(resultado.getHora());

        verify(repository).save(registro);
    }

    @Test
    void normalizarCorreoObservador() {
        registro.setObservador(" OBSERVADOR@RINCONSUR.CL ");

        when(turnoService.obtenerTurnoActual(correo))
            .thenReturn(turno);

        when(repository.save(registro))
            .thenReturn(registro);

        Registro resultado = service.guardarRegistro(registro);

        assertEquals(correo, resultado.getObservador());

        verify(turnoService).obtenerTurnoActual(correo);
    }

    @Test
    void asignarAccesoDesdeTurno() {
        registro.setAcceso("A4");
        turno.setAcceso("A2");

        when(turnoService.obtenerTurnoActual(correo))
            .thenReturn(turno);

        when(repository.save(registro))
            .thenReturn(registro);

        Registro resultado = service.guardarRegistro(registro);

        assertEquals("A2", resultado.getAcceso());
    }

    @Test
    void asignarFechaYHoraActual() {
        ZoneId zona = ZoneId.of("America/Santiago");

        when(turnoService.obtenerTurnoActual(correo))
            .thenReturn(turno);

        when(repository.save(registro))
            .thenReturn(registro);

        LocalDateTime antes = LocalDateTime.now(zona).withNano(0);

        Registro resultado = service.guardarRegistro(registro);

        LocalDateTime despues = LocalDateTime.now(zona).withNano(0);

        LocalDateTime fechaRegistro = LocalDateTime.of(
            resultado.getFecha(),
            resultado.getHora()
        );

        assertFalse(fechaRegistro.isBefore(antes));
        assertFalse(fechaRegistro.isAfter(despues));
        assertEquals(0, resultado.getHora().getNano());
    }

    @Test
    void impedirRegistroSinTurno() {
        when(turnoService.obtenerTurnoActual(correo))
            .thenThrow(new ResponseStatusException(
                HttpStatus.FORBIDDEN
            ));

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.guardarRegistro(registro)
        );

        assertEquals(
            HttpStatus.FORBIDDEN,
            excepcion.getStatusCode()
        );

        verify(repository, never()).save(any(Registro.class));
    }

    @Test
    void listarRegistrosCorrectamente() {
        when(repository.findAll())
            .thenReturn(List.of(registro));

        List<Registro> resultado = service.listarRegistros();

        assertEquals(1, resultado.size());
        assertEquals(registro, resultado.get(0));

        verify(repository).findAll();
    }

    @Test
    void listarRegistrosVacios() {
        when(repository.findAll())
            .thenReturn(List.of());

        assertTrue(service.listarRegistros().isEmpty());
    }

    @Test
    void buscarRegistroPorId() {
        when(repository.findById(1L))
            .thenReturn(Optional.of(registro));

        Optional<Registro> resultado = service.buscarPorId(1L);

        assertTrue(resultado.isPresent());
        assertEquals(registro, resultado.get());

        verify(repository).findById(1L);
    }

    @Test
    void buscarRegistroInexistente() {
        when(repository.findById(99L))
            .thenReturn(Optional.empty());

        assertTrue(service.buscarPorId(99L).isEmpty());
    }

    @Test
    void buscarRegistrosPorObservador() {
        when(repository.findByObservador(correo))
            .thenReturn(List.of(registro));

        List<Registro> resultado =
            service.buscarPorObservador(" OBSERVADOR@RINCONSUR.CL ");

        assertEquals(1, resultado.size());

        verify(repository).findByObservador(correo);
    }

    @Test
    void buscarRegistrosPorFecha() {
        when(repository.findByFecha(fecha))
            .thenReturn(List.of(registro));

        List<Registro> resultado = service.buscarPorFecha(fecha);

        assertEquals(1, resultado.size());

        verify(repository).findByFecha(fecha);
    }

    @Test
    void buscarRegistrosPorAcceso() {
        when(repository.findByAcceso("A1"))
            .thenReturn(List.of(registro));

        List<Registro> resultado = service.buscarPorAcceso("A1");

        assertEquals(1, resultado.size());

        verify(repository).findByAcceso("A1");
    }

    @Test
    void buscarRegistrosPorObservadorYFecha() {
        when(repository.findByObservadorAndFecha(correo, fecha))
            .thenReturn(List.of(registro));

        List<Registro> resultado =
            service.buscarPorObservadorYFecha(
                " OBSERVADOR@RINCONSUR.CL ",
                fecha
            );

        assertEquals(1, resultado.size());

        verify(repository).findByObservadorAndFecha(correo, fecha);
    }
}