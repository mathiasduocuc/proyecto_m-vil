package cl.security.token.service;

import cl.security.token.dto.*;
import cl.security.token.model.Usuario;
import cl.security.token.model.RecuperacionContrasena;
import cl.security.token.repository.UsuarioRepository;
import cl.security.token.repository.RecuperacionContrasenaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioServiceTest {

    private UsuarioRepository repository;
    private RecuperacionContrasenaRepository recuperacionRepository;
    private PasswordEncoder passwordEncoder;
    private CorreoService correoService;
    private UsuarioService service;
    private CrearUsuarioRequest crearRequest;
    private ActualizarUsuarioRequest actualizarRequest;
    private Usuario usuario;

    private final String correo = "observador@rinconsur.cl";
    private final String rut = "12345678-5";

    @BeforeEach
    void configurar() {
        repository = mock(UsuarioRepository.class);
        recuperacionRepository = mock(RecuperacionContrasenaRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        correoService = mock(CorreoService.class);

        service = new UsuarioService(
            repository,
            recuperacionRepository,
            passwordEncoder,
            correoService
        );

        crearRequest = mock(CrearUsuarioRequest.class);
        actualizarRequest = mock(ActualizarUsuarioRequest.class);

        usuario = Usuario.builder()
            .id(1L)
            .rut(rut)
            .nombres("Pedro")
            .apellidos("Gonzalez")
            .correo(correo)
            .telefono("912345678")
            .direccion("Santiago")
            .contrasena("clave-encriptada")
            .rol("OBSERVADOR")
            .activo(true)
            .cambioContrasenaPendiente(true)
            .versionToken(0L)
            .build();

        when(crearRequest.rut()).thenReturn(rut);
        when(crearRequest.nombres()).thenReturn(" Pedro ");
        when(crearRequest.apellidos()).thenReturn(" Gonzalez ");
        when(crearRequest.correo()).thenReturn(correo);
        when(crearRequest.telefono()).thenReturn("912345678");
        when(crearRequest.direccion()).thenReturn(" Santiago ");
        when(crearRequest.rol()).thenReturn("OBSERVADOR");

        when(actualizarRequest.rut()).thenReturn(rut);
        when(actualizarRequest.nombres()).thenReturn("Juan");
        when(actualizarRequest.apellidos()).thenReturn("Perez");
        when(actualizarRequest.correo()).thenReturn(correo);
        when(actualizarRequest.telefono()).thenReturn("987654321");
        when(actualizarRequest.direccion()).thenReturn("Conchali");

        when(passwordEncoder.encode(anyString()))
            .thenReturn("clave-encriptada");

        when(repository.buscarIdConBloqueo(1L))
            .thenReturn(Optional.of(usuario));
    }

    @Test
    void crearUsuarioCorrectamente() {
        service.crearUsuario(crearRequest);

        ArgumentCaptor<Usuario> captor =
            ArgumentCaptor.forClass(Usuario.class);

        verify(repository).saveAndFlush(captor.capture());

        Usuario guardado = captor.getValue();

        assertEquals(rut, guardado.getRut());
        assertEquals(correo, guardado.getCorreo());
        assertEquals("Pedro", guardado.getNombres());
        assertEquals("Gonzalez", guardado.getApellidos());
        assertEquals("Santiago", guardado.getDireccion());
        assertEquals("OBSERVADOR", guardado.getRol());
        assertEquals("clave-encriptada", guardado.getContrasena());
        assertTrue(guardado.isActivo());
        assertTrue(guardado.isCambioContrasenaPendiente());
        assertEquals(0L, guardado.getVersionToken());

        verify(correoService)
            .enviarContrasenaTemporal(eq(correo), anyString());
    }

    @Test
    void generarContrasenaTemporalSegura() {
        service.crearUsuario(crearRequest);

        ArgumentCaptor<String> captor =
            ArgumentCaptor.forClass(String.class);

        verify(correoService)
            .enviarContrasenaTemporal(eq(correo), captor.capture());

        String clave = captor.getValue();

        assertEquals(16, clave.length());
        assertTrue(clave.matches(".*[A-Z].*"));
        assertTrue(clave.matches(".*[a-z].*"));
        assertTrue(clave.matches(".*[0-9].*"));
        assertTrue(clave.matches(".*[!@#$%&*].*"));

        verify(passwordEncoder).encode(clave);
    }

    @Test
    void normalizarCorreoYRut() {
        when(crearRequest.correo())
            .thenReturn(" OBSERVADOR@RINCONSUR.CL ");

        when(crearRequest.rut())
            .thenReturn("12.345.678-5");

        service.crearUsuario(crearRequest);

        ArgumentCaptor<Usuario> captor =
            ArgumentCaptor.forClass(Usuario.class);

        verify(repository).saveAndFlush(captor.capture());

        assertEquals(correo, captor.getValue().getCorreo());
        assertEquals(rut, captor.getValue().getRut());
    }

    @Test
    void rechazarCorreoDuplicado() {
        when(repository.existsByCorreo(correo))
            .thenReturn(true);

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.crearUsuario(crearRequest)
        );

        assertEquals(HttpStatus.CONFLICT, excepcion.getStatusCode());

        verify(repository, never()).saveAndFlush(any(Usuario.class));
        verifyNoInteractions(correoService);
    }

    @Test
    void rechazarRutDuplicado() {
        when(repository.existsByRut(rut))
            .thenReturn(true);

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.crearUsuario(crearRequest)
        );

        assertEquals(HttpStatus.CONFLICT, excepcion.getStatusCode());

        verify(repository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void rechazarRolNoPermitido() {
        when(crearRequest.rol()).thenReturn("SUPERVISOR");

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.crearUsuario(crearRequest)
        );

        assertEquals(HttpStatus.BAD_REQUEST, excepcion.getStatusCode());

        verify(repository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void rechazarFormatoRutIncorrecto() {
        when(crearRequest.rut()).thenReturn("ABC");

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.crearUsuario(crearRequest)
        );

        assertEquals(HttpStatus.BAD_REQUEST, excepcion.getStatusCode());
        assertEquals("RUT no valido", excepcion.getReason());
    }

    @Test
    void rechazarDigitoVerificadorIncorrecto() {
        when(crearRequest.rut()).thenReturn("12345678-9");

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.crearUsuario(crearRequest)
        );

        assertEquals(HttpStatus.BAD_REQUEST, excepcion.getStatusCode());
    }

    @Test
    void aceptarRutConDigitoK() {
        when(crearRequest.rut()).thenReturn("10.000.013-k");

        service.crearUsuario(crearRequest);

        ArgumentCaptor<Usuario> captor =
            ArgumentCaptor.forClass(Usuario.class);

        verify(repository).saveAndFlush(captor.capture());

        assertEquals("10000013-K", captor.getValue().getRut());
    }

    @Test
    void aceptarRutConDigitoCero() {
        when(crearRequest.rut()).thenReturn("10.000.004-0");

        service.crearUsuario(crearRequest);

        ArgumentCaptor<Usuario> captor =
            ArgumentCaptor.forClass(Usuario.class);

        verify(repository).saveAndFlush(captor.capture());

        assertEquals("10000004-0", captor.getValue().getRut());
    }

    @Test
    void listarUsuariosCorrectamente() {
        when(repository.findByRol("OBSERVADOR"))
            .thenReturn(List.of(usuario));

        List<Usuario> resultado = service.listarUsuarios();

        assertEquals(1, resultado.size());
        assertSame(usuario, resultado.get(0));

        verify(repository).findByRol("OBSERVADOR");
    }

    @Test
    void listarUsuariosVacios() {
        when(repository.findByRol("OBSERVADOR"))
            .thenReturn(List.of());

        assertTrue(service.listarUsuarios().isEmpty());
    }

    @Test
    void actualizarUsuarioCorrectamente() {
        service.actualizarUsuario(1L, actualizarRequest);

        assertEquals("Juan", usuario.getNombres());
        assertEquals("Perez", usuario.getApellidos());
        assertEquals("987654321", usuario.getTelefono());
        assertEquals("Conchali", usuario.getDireccion());
        assertEquals(correo, usuario.getCorreo());

        verify(repository).save(usuario);
    }

    @Test
    void rechazarActualizacionCorreoDuplicado() {
        when(repository.existsByCorreoAndIdNot(correo, 1L))
            .thenReturn(true);

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.actualizarUsuario(1L, actualizarRequest)
        );

        assertEquals(HttpStatus.CONFLICT, excepcion.getStatusCode());

        verify(repository, never()).save(any(Usuario.class));
    }

    @Test
    void rechazarActualizacionRutDuplicado() {
        when(repository.existsByRutAndIdNot(rut, 1L))
            .thenReturn(true);

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.actualizarUsuario(1L, actualizarRequest)
        );

        assertEquals(HttpStatus.CONFLICT, excepcion.getStatusCode());
    }

    @Test
    void impedirCambioDeCorreo() {
        when(actualizarRequest.correo())
            .thenReturn("nuevo@rinconsur.cl");

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.actualizarUsuario(1L, actualizarRequest)
        );

        assertEquals(HttpStatus.BAD_REQUEST, excepcion.getStatusCode());

        verify(repository, never()).save(any(Usuario.class));
    }

    @Test
    void rechazarUsuarioInexistente() {
        when(repository.buscarIdConBloqueo(99L))
            .thenReturn(Optional.empty());

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.actualizarUsuario(99L, actualizarRequest)
        );

        assertEquals(HttpStatus.NOT_FOUND, excepcion.getStatusCode());
    }

    @Test
    void impedirModificarSupervisor() {
        usuario.setRol("SUPERVISOR");

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.actualizarUsuario(1L, actualizarRequest)
        );

        assertEquals(HttpStatus.FORBIDDEN, excepcion.getStatusCode());

        verify(repository, never()).save(any(Usuario.class));
    }

    @Test
    void deshabilitarUsuarioCorrectamente() {
        RecuperacionContrasena recuperacion =
            mock(RecuperacionContrasena.class);

        when(recuperacionRepository
            .findByUsuarioIdAndUtilizadoFalse(1L))
            .thenReturn(List.of(recuperacion));

        service.cambiarEstado(1L, false);

        assertFalse(usuario.isActivo());
        assertEquals(1L, usuario.getVersionToken());

        verify(recuperacion).setUtilizado(true);

        verify(recuperacionRepository)
            .saveAll(List.of(recuperacion));

        verify(repository).save(usuario);
    }

    @Test
    void habilitarUsuarioCorrectamente() {
        usuario.setActivo(false);

        when(recuperacionRepository
            .findByUsuarioIdAndUtilizadoFalse(1L))
            .thenReturn(List.of());

        service.cambiarEstado(1L, true);

        assertTrue(usuario.isActivo());
        assertEquals(1L, usuario.getVersionToken());

        verify(repository).save(usuario);
    }

    @Test
    void mantenerEstadoSinCambios() {
        service.cambiarEstado(1L, true);

        assertTrue(usuario.isActivo());
        assertEquals(0L, usuario.getVersionToken());

        verify(repository, never()).save(any(Usuario.class));
        verifyNoInteractions(recuperacionRepository);
    }

    @Test
    void impedirDeshabilitarSupervisor() {
        usuario.setRol("SUPERVISOR");

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.cambiarEstado(1L, false)
        );

        assertEquals(HttpStatus.FORBIDDEN, excepcion.getStatusCode());
        assertTrue(usuario.isActivo());

        verify(repository, never()).save(any(Usuario.class));
    }
}