package cl.security.token.service;

import cl.security.token.model.Usuario;
import cl.security.token.model.RecuperacionContrasena;
import cl.security.token.repository.UsuarioRepository;
import cl.security.token.repository.RecuperacionContrasenaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecuperacionContrasenaServiceTest {

    private UsuarioRepository usuarioRepository;
    private RecuperacionContrasenaRepository recuperacionRepository;
    private PasswordEncoder passwordEncoder;
    private CorreoService correoService;
    private RecuperacionContrasenaService service;
    private Usuario usuario;
    private RecuperacionContrasena recuperacion;

    private final String correo = "observador@rinconsur.cl";
    private final String codigo = "123456";
    private final String nuevaClave = "NuevaClave2026!";

    @BeforeEach
    void configurar() {
        usuarioRepository = mock(UsuarioRepository.class);
        recuperacionRepository =
            mock(RecuperacionContrasenaRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        correoService = mock(CorreoService.class);

        service = new RecuperacionContrasenaService(
            usuarioRepository,
            recuperacionRepository,
            passwordEncoder,
            correoService
        );

        usuario = Usuario.builder()
            .id(1L)
            .correo(correo)
            .contrasena("clave-anterior-hash")
            .rol("OBSERVADOR")
            .activo(true)
            .cambioContrasenaPendiente(true)
            .versionToken(0L)
            .build();

        recuperacion = RecuperacionContrasena.builder()
            .usuario(usuario)
            .codigoHash("codigo-hash")
            .fechaCreacion(LocalDateTime.now().minusMinutes(2))
            .fechaExpiracion(LocalDateTime.now().plusMinutes(10))
            .utilizado(false)
            .intentos(0)
            .build();

        when(usuarioRepository.buscarCorreoConBloqueo(correo))
            .thenReturn(Optional.of(usuario));

        when(recuperacionRepository
            .findFirstByUsuarioIdOrderByIdDesc(1L))
            .thenReturn(Optional.empty());

        when(recuperacionRepository
            .findFirstByUsuarioIdAndUtilizadoFalseOrderByIdDesc(1L))
            .thenReturn(Optional.of(recuperacion));

        when(recuperacionRepository
            .findByUsuarioIdAndUtilizadoFalse(1L))
            .thenReturn(List.of(recuperacion));

        when(passwordEncoder.encode(anyString()))
            .thenReturn("nuevo-hash");

        when(passwordEncoder.matches(codigo, "codigo-hash"))
            .thenReturn(true);
    }

    @Test
    void solicitarCodigoCorrectamente() {
        service.solicitarCodigo(correo);

        ArgumentCaptor<RecuperacionContrasena> captor =
            ArgumentCaptor.forClass(RecuperacionContrasena.class);

        verify(recuperacionRepository)
            .saveAndFlush(captor.capture());

        RecuperacionContrasena guardado = captor.getValue();

        assertSame(usuario, guardado.getUsuario());
        assertEquals("nuevo-hash", guardado.getCodigoHash());
        assertFalse(guardado.isUtilizado());
        assertEquals(0, guardado.getIntentos());

        assertEquals(
            guardado.getFechaCreacion().plusMinutes(10),
            guardado.getFechaExpiracion()
        );

        ArgumentCaptor<String> codigoCaptor =
            ArgumentCaptor.forClass(String.class);

        verify(correoService)
            .enviarCodigoRecuperacion(
                eq(correo), codigoCaptor.capture()
            );

        assertTrue(codigoCaptor.getValue().matches("[0-9]{6}"));

        verify(passwordEncoder).encode(codigoCaptor.getValue());
    }

    @Test
    void normalizarCorreoAlSolicitarCodigo() {
        service.solicitarCodigo(" OBSERVADOR@RINCONSUR.CL ");

        verify(usuarioRepository)
            .buscarCorreoConBloqueo(correo);

        verify(correoService)
            .enviarCodigoRecuperacion(eq(correo), anyString());
    }

    @Test
    void noEnviarCodigoUsuarioInexistente() {
        when(usuarioRepository.buscarCorreoConBloqueo(correo))
            .thenReturn(Optional.empty());

        service.solicitarCodigo(correo);

        verifyNoInteractions(correoService);
        verifyNoInteractions(recuperacionRepository);
    }

    @Test
    void noEnviarCodigoUsuarioInactivo() {
        usuario.setActivo(false);

        service.solicitarCodigo(correo);

        verifyNoInteractions(correoService);
        verifyNoInteractions(recuperacionRepository);
    }

    @Test
    void impedirSolicitudReciente() {
        recuperacion.setFechaCreacion(LocalDateTime.now());

        when(recuperacionRepository
            .findFirstByUsuarioIdOrderByIdDesc(1L))
            .thenReturn(Optional.of(recuperacion));

        service.solicitarCodigo(correo);

        verifyNoInteractions(correoService);

        verify(recuperacionRepository, never())
            .saveAndFlush(any(RecuperacionContrasena.class));
    }

    @Test
    void permitirSolicitudDespuesDeUnMinuto() {
        recuperacion.setFechaCreacion(
            LocalDateTime.now().minusMinutes(2)
        );

        when(recuperacionRepository
            .findFirstByUsuarioIdOrderByIdDesc(1L))
            .thenReturn(Optional.of(recuperacion));

        service.solicitarCodigo(correo);

        verify(correoService)
            .enviarCodigoRecuperacion(eq(correo), anyString());
    }

    @Test
    void invalidarCodigosAnteriores() {
        service.solicitarCodigo(correo);

        assertTrue(recuperacion.isUtilizado());

        verify(recuperacionRepository)
            .saveAll(List.of(recuperacion));
    }

    @Test
    void restablecerContrasenaCorrectamente() {
        boolean resultado = service.restablecerContrasena(
            correo, codigo, nuevaClave
        );

        assertTrue(resultado);
        assertEquals("nuevo-hash", usuario.getContrasena());
        assertFalse(usuario.isCambioContrasenaPendiente());
        assertEquals(1L, usuario.getVersionToken());
        assertTrue(recuperacion.isUtilizado());

        verify(usuarioRepository).save(usuario);

        verify(recuperacionRepository)
            .saveAll(List.of(recuperacion));
    }

    @Test
    void rechazarContrasenaInsegura() {
        assertFalse(service.restablecerContrasena(
            correo, codigo, "1234"
        ));

        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void rechazarCodigoNulo() {
        assertFalse(service.restablecerContrasena(
            correo, null, nuevaClave
        ));

        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void rechazarCodigoFormatoIncorrecto() {
        assertFalse(service.restablecerContrasena(
            correo, "ABC123", nuevaClave
        ));

        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void rechazarCodigoCorto() {
        assertFalse(service.restablecerContrasena(
            correo, "123", nuevaClave
        ));

        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void rechazarRestablecimientoUsuarioInexistente() {
        when(usuarioRepository.buscarCorreoConBloqueo(correo))
            .thenReturn(Optional.empty());

        assertFalse(service.restablecerContrasena(
            correo, codigo, nuevaClave
        ));

        verify(usuarioRepository, never())
            .save(any(Usuario.class));
    }

    @Test
    void rechazarRestablecimientoUsuarioInactivo() {
        usuario.setActivo(false);

        assertFalse(service.restablecerContrasena(
            correo, codigo, nuevaClave
        ));

        verify(usuarioRepository, never())
            .save(any(Usuario.class));
    }

    @Test
    void rechazarSinCodigoRegistrado() {
        when(recuperacionRepository
            .findFirstByUsuarioIdAndUtilizadoFalseOrderByIdDesc(1L))
            .thenReturn(Optional.empty());

        assertFalse(service.restablecerContrasena(
            correo, codigo, nuevaClave
        ));
    }

    @Test
    void rechazarCodigoExpirado() {
        recuperacion.setFechaExpiracion(
            LocalDateTime.now().minusMinutes(1)
        );

        assertFalse(service.restablecerContrasena(
            correo, codigo, nuevaClave
        ));

        assertTrue(recuperacion.isUtilizado());

        verify(recuperacionRepository).save(recuperacion);

        verify(usuarioRepository, never())
            .save(any(Usuario.class));
    }

    @Test
    void rechazarCodigoConCincoIntentos() {
        recuperacion.setIntentos(5);

        assertFalse(service.restablecerContrasena(
            correo, codigo, nuevaClave
        ));

        assertTrue(recuperacion.isUtilizado());

        verify(recuperacionRepository).save(recuperacion);
    }

    @Test
    void aumentarIntentosConCodigoIncorrecto() {
        when(passwordEncoder.matches(codigo, "codigo-hash"))
            .thenReturn(false);

        assertFalse(service.restablecerContrasena(
            correo, codigo, nuevaClave
        ));

        assertEquals(1, recuperacion.getIntentos());
        assertFalse(recuperacion.isUtilizado());

        verify(recuperacionRepository).save(recuperacion);
    }

    @Test
    void bloquearCodigoEnQuintoIntento() {
        recuperacion.setIntentos(4);

        when(passwordEncoder.matches(codigo, "codigo-hash"))
            .thenReturn(false);

        assertFalse(service.restablecerContrasena(
            correo, codigo, nuevaClave
        ));

        assertEquals(5, recuperacion.getIntentos());
        assertTrue(recuperacion.isUtilizado());

        verify(recuperacionRepository).save(recuperacion);
    }

    @Test
    void rechazarMismaContrasenaAnterior() {
        when(passwordEncoder.matches(
            nuevaClave, usuario.getContrasena()
        )).thenReturn(true);

        assertFalse(service.restablecerContrasena(
            correo, codigo, nuevaClave
        ));

        verify(usuarioRepository, never())
            .save(any(Usuario.class));
    }

    @Test
    void aceptarContrasenaSegura() {
        assertTrue(service.validarContrasena("AccesoSur2026!"));
    }

    @Test
    void rechazarContrasenaNula() {
        assertFalse(service.validarContrasena(null));
    }

    @Test
    void rechazarContrasenaVacia() {
        assertFalse(service.validarContrasena(""));
    }

    @Test
    void rechazarContrasenaMenorAOchoCaracteres() {
        assertFalse(service.validarContrasena("Ab1!"));
    }

    @Test
    void rechazarContrasenaSinMayusculas() {
        assertFalse(service.validarContrasena("accesosur2026!"));
    }

    @Test
    void rechazarContrasenaSinMinusculas() {
        assertFalse(service.validarContrasena("ACCESOSUR2026!"));
    }

    @Test
    void rechazarContrasenaSinNumeros() {
        assertFalse(service.validarContrasena("AccesoSur!"));
    }

    @Test
    void rechazarContrasenaSinCaracterEspecial() {
        assertFalse(service.validarContrasena("AccesoSur2026"));
    }

    @Test
    void rechazarContrasenaMayorA72Bytes() {
        assertFalse(service.validarContrasena(
            "Aa1!" + "a".repeat(73)
        ));
    }

    @Test
    void aceptarContrasenaDe72Bytes() {
        assertTrue(service.validarContrasena(
            "Aa1!" + "a".repeat(68)
        ));
    }
}