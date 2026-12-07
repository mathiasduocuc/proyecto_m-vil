package cl.security.token.controller;

import cl.security.token.dto.*;
import cl.security.token.model.Usuario;
import cl.security.token.model.RecuperacionContrasena;
import cl.security.token.repository.UsuarioRepository;
import cl.security.token.repository.RecuperacionContrasenaRepository;
import cl.security.token.security.JwtService;
import cl.security.token.service.UsuarioService;
import cl.security.token.service.RecuperacionContrasenaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.List;
import java.util.Optional;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class AuthControllerTest {

    private AuthenticationManager authenticationManager;
    private UsuarioRepository usuarioRepository;
    private RecuperacionContrasenaRepository recuperacionRepository;
    private JwtService jwtService;
    private PasswordEncoder passwordEncoder;
    private UsuarioService usuarioService;
    private RecuperacionContrasenaService recuperacionService;
    private AuthController controller;
    private Authentication authentication;
    private Usuario usuario;

    private static final String CORREO = "observador@rinconsur.cl";
    private static final String ACTUAL = "Actual123!";
    private static final String NUEVA = "Nueva123!";
    private static final String HASH = "hash-actual";

    @BeforeEach
    void configurar() {
        authenticationManager = mock(AuthenticationManager.class);
        usuarioRepository = mock(UsuarioRepository.class);
        recuperacionRepository = mock(RecuperacionContrasenaRepository.class);
        jwtService = mock(JwtService.class);
        passwordEncoder = mock(PasswordEncoder.class);
        usuarioService = mock(UsuarioService.class);
        recuperacionService = mock(RecuperacionContrasenaService.class);
        authentication = mock(Authentication.class);

        controller = new AuthController(
            authenticationManager,
            usuarioRepository,
            recuperacionRepository,
            jwtService,
            passwordEncoder,
            usuarioService,
            recuperacionService
        );

        usuario = Usuario.builder()
            .id(1L)
            .rut("12345678-5")
            .nombres("Pedro")
            .apellidos("Gonzalez")
            .correo(CORREO)
            .contrasena(HASH)
            .rol("OBSERVADOR")
            .activo(true)
            .cambioContrasenaPendiente(false)
            .versionToken(0L)
            .build();
    }

    @Test
    void loginCorrecto() {
        configurarLogin();

        var respuesta = controller.login(
            new AuthRequest(CORREO, ACTUAL)
        );

        assertEquals(200, respuesta.getStatusCode().value());

        AuthResponse body = (AuthResponse) respuesta.getBody();

        assertNotNull(body);
        assertEquals("token-prueba", body.token());
        assertEquals("OBSERVADOR", body.rol());
        assertEquals(CORREO, body.correo());
        assertFalse(body.cambioContrasenaPendiente());
    }

    @Test
    void loginConCambioPendiente() {
        usuario.setCambioContrasenaPendiente(true);
        configurarLogin();

        var respuesta = controller.login(
            new AuthRequest(CORREO, ACTUAL)
        );

        assertEquals(200, respuesta.getStatusCode().value());

        AuthResponse body = (AuthResponse) respuesta.getBody();

        assertNotNull(body);
        assertTrue(body.cambioContrasenaPendiente());
    }

    @Test
    void loginNormalizaCorreo() {
        configurarLogin();

        var respuesta = controller.login(
            new AuthRequest(
                " OBSERVADOR@RINCONSUR.CL ",
                ACTUAL
            )
        );

        assertEquals(200, respuesta.getStatusCode().value());

        verify(authenticationManager).authenticate(
            argThat(a -> CORREO.equals(a.getName()))
        );
    }

    @Test
    void loginUsuarioDeshabilitado() {
        usuario.setActivo(false);
        configurarLogin();

        var respuesta = controller.login(
            new AuthRequest(CORREO, ACTUAL)
        );

        assertEquals(401, respuesta.getStatusCode().value());
        verifyNoInteractions(jwtService);
    }

    @Test
    void loginCredencialesIncorrectas() {
        when(authenticationManager.authenticate(any()))
            .thenThrow(new BadCredentialsException("Error"));

        var respuesta = controller.login(
            new AuthRequest(CORREO, "incorrecta")
        );

        assertEquals(401, respuesta.getStatusCode().value());

        assertEquals(
            Map.of("mensaje", "Credenciales incorrectas"),
            respuesta.getBody()
        );
    }

    @Test
    void listarUsuarios() {
        when(usuarioService.listarUsuarios())
            .thenReturn(List.of(usuario));

        var respuesta = controller.getAllUsers();

        assertEquals(200, respuesta.getStatusCode().value());
        assertEquals(List.of(usuario), respuesta.getBody());

        verify(usuarioService).listarUsuarios();
    }

    @Test
    void listarUsuariosVacio() {
        when(usuarioService.listarUsuarios())
            .thenReturn(List.of());

        var respuesta = controller.getAllUsers();

        assertEquals(200, respuesta.getStatusCode().value());
        assertEquals(List.of(), respuesta.getBody());
    }

    @Test
    void crearUsuario() {
        CrearUsuarioRequest request = new CrearUsuarioRequest(
            "12345678-5",
            "Pedro",
            "Gonzalez",
            CORREO,
            "912345678",
            "Santiago 123",
            "OBSERVADOR"
        );

        var respuesta = controller.crearUsuario(request);

        assertEquals(201, respuesta.getStatusCode().value());

        verify(usuarioService).crearUsuario(request);
    }

    @Test
    void actualizarUsuario() {
        ActualizarUsuarioRequest request =
            new ActualizarUsuarioRequest(
                "12345678-5",
                "Pedro",
                "Gonzalez",
                CORREO,
                "912345678",
                "Santiago 456"
            );

        var respuesta = controller.actualizarUsuario(1L, request);

        assertEquals(200, respuesta.getStatusCode().value());

        verify(usuarioService).actualizarUsuario(1L, request);
    }

    @Test
    void habilitarUsuario() {
        var respuesta = controller.cambiarEstado(
            1L, new CambiarEstadoUsuarioRequest(true)
        );

        assertEquals(200, respuesta.getStatusCode().value());

        assertEquals(
            Map.of("mensaje", "Usuario habilitado correctamente"),
            respuesta.getBody()
        );

        verify(usuarioService).cambiarEstado(1L, true);
    }

    @Test
    void deshabilitarUsuario() {
        var respuesta = controller.cambiarEstado(
            1L, new CambiarEstadoUsuarioRequest(false)
        );

        assertEquals(200, respuesta.getStatusCode().value());

        assertEquals(
            Map.of("mensaje", "Usuario deshabilitado correctamente"),
            respuesta.getBody()
        );

        verify(usuarioService).cambiarEstado(1L, false);
    }

    @Test
    void solicitarCodigo() {
        var respuesta = controller.solicitarCodigo(
            new SolicitarCodigoRequest(
                " OBSERVADOR@RINCONSUR.CL "
            )
        );

        assertEquals(200, respuesta.getStatusCode().value());

        verify(recuperacionService).solicitarCodigo(CORREO);
    }

    @Test
    void restablecerContrasenaCorrectamente() {
        when(recuperacionService.restablecerContrasena(
            CORREO, "123456", NUEVA
        )).thenReturn(true);

        var respuesta = controller.restablecerContrasena(
            new RestablecerContrasenaRequest(
                CORREO, "123456", NUEVA
            )
        );

        assertEquals(200, respuesta.getStatusCode().value());
    }

    @Test
    void restablecerContrasenaIncorrectamente() {
        when(recuperacionService.restablecerContrasena(
            CORREO, "123456", NUEVA
        )).thenReturn(false);

        var respuesta = controller.restablecerContrasena(
            new RestablecerContrasenaRequest(
                CORREO, "123456", NUEVA
            )
        );

        assertEquals(400, respuesta.getStatusCode().value());
    }

    @Test
    void cambiarContrasenaUsuarioNoEncontrado() {
        when(authentication.getName()).thenReturn(CORREO);

        when(usuarioRepository.buscarCorreoConBloqueo(CORREO))
            .thenReturn(Optional.empty());

        var respuesta = cambiarContrasena();

        assertEquals(403, respuesta.getStatusCode().value());

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarContrasenaUsuarioDeshabilitado() {
        usuario.setActivo(false);
        configurarSesion();

        var respuesta = cambiarContrasena();

        assertEquals(403, respuesta.getStatusCode().value());

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarContrasenaPrincipalIncorrecto() {
        configurarSesion();

        when(authentication.getPrincipal())
            .thenReturn("principal-incorrecto");

        var respuesta = cambiarContrasena();

        assertEquals(401, respuesta.getStatusCode().value());

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarContrasenaVersionIncorrecta() {
        configurarSesion();

        Usuario autenticado = Usuario.builder()
            .id(1L)
            .correo(CORREO)
            .versionToken(5L)
            .build();

        when(authentication.getPrincipal())
            .thenReturn(autenticado);

        var respuesta = cambiarContrasena();

        assertEquals(401, respuesta.getStatusCode().value());

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarContrasenaActualIncorrecta() {
        configurarSesion();

        when(passwordEncoder.matches(ACTUAL, HASH))
            .thenReturn(false);

        var respuesta = cambiarContrasena();

        assertEquals(400, respuesta.getStatusCode().value());

        assertEquals(
            Map.of("mensaje", "La contrasena actual es incorrecta"),
            respuesta.getBody()
        );

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarContrasenaSinReglasSeguridad() {
        configurarSesion();

        when(passwordEncoder.matches(ACTUAL, HASH))
            .thenReturn(true);

        when(recuperacionService.validarContrasena(NUEVA))
            .thenReturn(false);

        var respuesta = cambiarContrasena();

        assertEquals(400, respuesta.getStatusCode().value());

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarContrasenaIgualAnterior() {
        configurarSesion();

        when(passwordEncoder.matches(ACTUAL, HASH))
            .thenReturn(true);

        when(recuperacionService.validarContrasena(NUEVA))
            .thenReturn(true);

        when(passwordEncoder.matches(NUEVA, HASH))
            .thenReturn(true);

        var respuesta = cambiarContrasena();

        assertEquals(400, respuesta.getStatusCode().value());

        assertEquals(
            Map.of("mensaje", "La nueva contrasena debe ser diferente"),
            respuesta.getBody()
        );

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarContrasenaCorrectamente() {
        configurarSesion();

        usuario.setCambioContrasenaPendiente(true);

        when(passwordEncoder.matches(ACTUAL, HASH))
            .thenReturn(true);

        when(recuperacionService.validarContrasena(NUEVA))
            .thenReturn(true);

        when(passwordEncoder.matches(NUEVA, HASH))
            .thenReturn(false);

        when(passwordEncoder.encode(NUEVA))
            .thenReturn("hash-nuevo");

        RecuperacionContrasena recuperacion =
            RecuperacionContrasena.builder()
                .utilizado(false)
                .build();

        when(recuperacionRepository
            .findByUsuarioIdAndUtilizadoFalse(1L))
            .thenReturn(List.of(recuperacion));

        var respuesta = cambiarContrasena();

        assertEquals(200, respuesta.getStatusCode().value());
        assertEquals("hash-nuevo", usuario.getContrasena());
        assertFalse(usuario.isCambioContrasenaPendiente());
        assertEquals(Long.valueOf(1), usuario.getVersionToken());
        assertTrue(recuperacion.isUtilizado());

        verify(usuarioRepository).save(usuario);

        verify(recuperacionRepository)
            .saveAll(List.of(recuperacion));
    }

    private void configurarLogin() {
        when(authenticationManager.authenticate(any()))
            .thenReturn(authentication);

        when(authentication.getPrincipal())
            .thenReturn(usuario);

        when(jwtService.generateToken(usuario, usuario.getRol()))
            .thenReturn("token-prueba");
    }

    private void configurarSesion() {
        when(authentication.getName()).thenReturn(CORREO);

        when(authentication.getPrincipal())
            .thenReturn(usuario);

        when(usuarioRepository.buscarCorreoConBloqueo(CORREO))
            .thenReturn(Optional.of(usuario));
    }

    private org.springframework.http.ResponseEntity<?> cambiarContrasena() {
        return controller.cambiarContrasena(
            authentication,
            new CambiarContrasenaRequest(ACTUAL, NUEVA)
        );
    }
}