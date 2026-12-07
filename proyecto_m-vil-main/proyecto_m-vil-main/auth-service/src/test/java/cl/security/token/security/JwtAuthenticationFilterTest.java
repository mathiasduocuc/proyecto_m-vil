package cl.security.token.security;

import cl.security.token.model.Usuario;
import cl.security.token.service.CustomUserDetailsService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    private JwtService jwtService;
    private CustomUserDetailsService userDetailsService;
    private JwtAuthenticationFilter filtro;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private FilterChain filterChain;
    private Usuario usuario;

    @BeforeEach
    void configurar() {
        SecurityContextHolder.clearContext();

        jwtService = mock(JwtService.class);
        userDetailsService = mock(CustomUserDetailsService.class);

        filtro = new JwtAuthenticationFilter(
            jwtService, userDetailsService
        );

        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        filterChain = mock(FilterChain.class);

        request.setMethod("GET");
        request.setServletPath("/api/auth/users");

        usuario = Usuario.builder()
            .id(1L)
            .correo("observador@rinconsur.cl")
            .contrasena("Clave123!")
            .rol("OBSERVADOR")
            .activo(true)
            .cambioContrasenaPendiente(false)
            .versionToken(0L)
            .build();
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void permitirRutaLogin() {
        assertTrue(esRutaPublica(
            "POST", "/api/auth/login"
        ));
    }

    @Test
    void permitirSolicitarCodigo() {
        assertTrue(esRutaPublica(
            "POST", "/api/auth/solicitar-codigo"
        ));
    }

    @Test
    void permitirRestablecerContrasena() {
        assertTrue(esRutaPublica(
            "PUT", "/api/auth/restablecer-contrasena"
        ));
    }

    @Test
    void permitirSwaggerHtml() {
        assertTrue(esRutaPublica(
            "GET", "/swagger-ui.html"
        ));
    }

    @Test
    void permitirSwaggerRecursos() {
        assertTrue(esRutaPublica(
            "GET", "/swagger-ui/index.html"
        ));
    }

    @Test
    void permitirDocumentacionApi() {
        assertTrue(esRutaPublica(
            "GET", "/v3/api-docs"
        ));
    }

    @Test
    void permitirDocumentacionAdicional() {
        assertTrue(esRutaPublica(
            "GET", "/v3/api-docs/swagger-config"
        ));
    }

    @Test
    void filtrarRutaProtegida() {
        assertFalse(esRutaPublica(
            "GET", "/api/auth/users"
        ));
    }

    @Test
    void filtrarLoginConMetodoIncorrecto() {
        assertFalse(esRutaPublica(
            "GET", "/api/auth/login"
        ));
    }

    @Test
    void filtrarPostProtegido() {
        assertFalse(esRutaPublica(
            "POST", "/api/auth/crear-usuario"
        ));
    }

    @Test
    void filtrarPutProtegido() {
        assertFalse(esRutaPublica(
            "PUT", "/api/auth/cambiar-contrasena"
        ));
    }

    @Test
    void continuarSinAuthorization() throws Exception {
        ejecutarFiltro();

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtService);
    }

    @Test
    void continuarConAuthorizationIncorrecto() throws Exception {
        request.addHeader("Authorization", "Basic prueba");

        ejecutarFiltro();

        verify(filterChain).doFilter(request, response);
        verifyNoInteractions(jwtService);
    }

    @Test
    void rechazarCorreoNulo() throws Exception {
        agregarToken();

        when(jwtService.extractUsername("token-prueba"))
            .thenReturn(null);

        ejecutarFiltro();

        verificarRechazo(401);
    }

    @Test
    void rechazarCorreoVacio() throws Exception {
        agregarToken();

        when(jwtService.extractUsername("token-prueba"))
            .thenReturn(" ");

        ejecutarFiltro();

        verificarRechazo(401);
    }

    @Test
    void rechazarUsuarioIncorrecto() throws Exception {
        agregarToken();

        when(jwtService.extractUsername("token-prueba"))
            .thenReturn(usuario.getCorreo());

        when(userDetailsService.loadUserByUsername(
            usuario.getCorreo()
        )).thenReturn(mock(UserDetails.class));

        ejecutarFiltro();

        verificarRechazo(401);
    }

    @Test
    void rechazarUsuarioDeshabilitado() throws Exception {
        usuario.setActivo(false);

        configurarTokenValido();

        ejecutarFiltro();

        verificarRechazo(403);
    }

    @Test
    void rechazarTokenNoValido() throws Exception {
        configurarTokenValido();

        when(jwtService.isTokenValid(
            "token-prueba", usuario
        )).thenReturn(false);

        ejecutarFiltro();

        verificarRechazo(401);
    }

    @Test
    void autenticarObservador() throws Exception {
        configurarTokenValido();

        ejecutarFiltro();

        verificarAutenticacion("ROLE_OBSERVADOR");
    }

    @Test
    void autenticarSupervisor() throws Exception {
        usuario.setRol("SUPERVISOR");

        configurarTokenValido();

        ejecutarFiltro();

        verificarAutenticacion("ROLE_SUPERVISOR");
    }

    @Test
    void rechazarUsuarioConCambioPendiente() throws Exception {
        usuario.setCambioContrasenaPendiente(true);

        configurarTokenValido();

        ejecutarFiltro();

        verificarRechazo(403);
    }

    @Test
    void permitirCambioContrasenaPendiente() throws Exception {
        usuario.setCambioContrasenaPendiente(true);

        request.setMethod("PUT");
        request.setServletPath(
            "/api/auth/cambiar-contrasena"
        );

        configurarTokenValido();

        ejecutarFiltro();

        verificarAutenticacion("ROLE_CAMBIO_CONTRASENA");
    }

    @Test
    void rechazarCambioPendienteConRutaIncorrecta()
            throws Exception {

        usuario.setCambioContrasenaPendiente(true);

        request.setMethod("PUT");
        request.setServletPath("/api/auth/usuarios/1");

        configurarTokenValido();

        ejecutarFiltro();

        verificarRechazo(403);
    }

    @Test
    void rechazarCambioPendienteConMetodoIncorrecto()
            throws Exception {

        usuario.setCambioContrasenaPendiente(true);

        request.setMethod("POST");
        request.setServletPath(
            "/api/auth/cambiar-contrasena"
        );

        configurarTokenValido();

        ejecutarFiltro();

        verificarRechazo(403);
    }

    @Test
    void manejarJwtException() throws Exception {
        agregarToken();

        when(jwtService.extractUsername("token-prueba"))
            .thenThrow(new JwtException("Token invalido"));

        ejecutarFiltro();

        verificarRechazo(401);
    }

    @Test
    void manejarIllegalArgumentException() throws Exception {
        agregarToken();

        when(jwtService.extractUsername("token-prueba"))
            .thenThrow(new IllegalArgumentException());

        ejecutarFiltro();

        verificarRechazo(401);
    }

    @Test
    void manejarUsuarioNoEncontrado() throws Exception {
        agregarToken();

        when(jwtService.extractUsername("token-prueba"))
            .thenReturn(usuario.getCorreo());

        when(userDetailsService.loadUserByUsername(
            usuario.getCorreo()
        )).thenThrow(
            new UsernameNotFoundException("Usuario no encontrado")
        );

        ejecutarFiltro();

        verificarRechazo(401);
    }

    private boolean esRutaPublica(String metodo, String ruta) {
        request.setMethod(metodo);
        request.setServletPath(ruta);

        return filtro.shouldNotFilter(request);
    }

    private void agregarToken() {
        request.addHeader(
            "Authorization", "Bearer token-prueba"
        );
    }

    private void configurarTokenValido() {
        agregarToken();

        when(jwtService.extractUsername("token-prueba"))
            .thenReturn(usuario.getCorreo());

        when(userDetailsService.loadUserByUsername(
            usuario.getCorreo()
        )).thenReturn(usuario);

        when(jwtService.isTokenValid(
            "token-prueba", usuario
        )).thenReturn(true);
    }

    private void ejecutarFiltro() throws Exception {
        filtro.doFilterInternal(
            request, response, filterChain
        );
    }

    private void verificarRechazo(int estado) {
        assertEquals(estado, response.getStatus());

        assertNull(
            SecurityContextHolder.getContext()
                .getAuthentication()
        );

        verifyNoInteractions(filterChain);
    }

    private void verificarAutenticacion(String rol)
            throws Exception {

        var autenticacion = SecurityContextHolder
            .getContext().getAuthentication();

        assertNotNull(autenticacion);
        assertTrue(autenticacion.isAuthenticated());
        assertEquals(usuario, autenticacion.getPrincipal());

        assertTrue(
            autenticacion.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals(rol))
        );

        verify(filterChain).doFilter(request, response);
    }
}