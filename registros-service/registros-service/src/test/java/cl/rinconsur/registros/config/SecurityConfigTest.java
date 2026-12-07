package cl.rinconsur.registros.config;

import cl.rinconsur.registros.controller.RegistroController;
import cl.rinconsur.registros.controller.TurnoController;
import cl.rinconsur.registros.service.RegistroService;
import cl.rinconsur.registros.service.TurnoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({
    RegistroController.class,
    TurnoController.class
})
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
    "jwt.secret=clave-prueba-seguridad-123456789012345678901234567890",
    "eureka.client.enabled=false"
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SecurityConfig securityConfig;

    @Autowired
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private RegistroService registroService;

    @MockitoBean
    private TurnoService turnoService;

    @Test
    void crearJwtDecoderCorrectamente() {
        assertNotNull(jwtDecoder);
        assertNotNull(securityConfig.jwtDecoder());
    }

    @Test
    void convertirRolSupervisor() {
        Jwt token = Jwt.withTokenValue("token-prueba")
            .header("alg", "HS384")
            .subject("supervisor@rinconsur.cl")
            .claim("rol", "SUPERVISOR")
            .build();

        var autenticacion = securityConfig
            .jwtAuthenticationConverter()
            .convert(token);

        assertNotNull(autenticacion);

        assertTrue(autenticacion.getAuthorities().contains(
            new SimpleGrantedAuthority("ROLE_SUPERVISOR")
        ));
    }

    @Test
    void convertirRolObservador() {
        Jwt token = Jwt.withTokenValue("token-prueba")
            .header("alg", "HS384")
            .subject("observador@rinconsur.cl")
            .claim("rol", "OBSERVADOR")
            .build();

        var autenticacion = securityConfig
            .jwtAuthenticationConverter()
            .convert(token);

        assertNotNull(autenticacion);

        assertTrue(autenticacion.getAuthorities().contains(
            new SimpleGrantedAuthority("ROLE_OBSERVADOR")
        ));
    }

    @Test
    void rechazarSolicitudSinToken() throws Exception {
        mockMvc.perform(get("/api/registros"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void permitirSupervisorListarRegistros() throws Exception {
        when(registroService.listarRegistros())
            .thenReturn(List.of());

        mockMvc.perform(get("/api/registros")
            .with(jwt().authorities(
                new SimpleGrantedAuthority("ROLE_SUPERVISOR")
            )))
            .andExpect(status().isOk());
    }

    @Test
    void impedirObservadorListarTodosLosRegistros() throws Exception {
        mockMvc.perform(get("/api/registros")
            .with(jwt().authorities(
                new SimpleGrantedAuthority("ROLE_OBSERVADOR")
            )))
            .andExpect(status().isForbidden());
    }

    @Test
    void permitirObservadorConsultarMisRegistros() throws Exception {
        String correo = "observador@rinconsur.cl";

        when(registroService.buscarPorObservador(correo))
            .thenReturn(List.of());

        mockMvc.perform(get("/api/registros/mis-registros")
            .with(jwt()
                .jwt(token -> token.subject(correo))
                .authorities(
                    new SimpleGrantedAuthority("ROLE_OBSERVADOR")
                )))
            .andExpect(status().isOk());

        verify(registroService).buscarPorObservador(correo);
    }

    @Test
    void impedirSupervisorConsultarMisRegistros() throws Exception {
        mockMvc.perform(get("/api/registros/mis-registros")
            .with(jwt().authorities(
                new SimpleGrantedAuthority("ROLE_SUPERVISOR")
            )))
            .andExpect(status().isForbidden());
    }

    @Test
    void permitirSupervisorListarTurnos() throws Exception {
        when(turnoService.listarTurnos())
            .thenReturn(List.of());

        mockMvc.perform(get("/api/turnos")
            .with(jwt().authorities(
                new SimpleGrantedAuthority("ROLE_SUPERVISOR")
            )))
            .andExpect(status().isOk());
    }

    @Test
    void impedirObservadorListarTodosLosTurnos() throws Exception {
        mockMvc.perform(get("/api/turnos")
            .with(jwt().authorities(
                new SimpleGrantedAuthority("ROLE_OBSERVADOR")
            )))
            .andExpect(status().isForbidden());
    }

    @Test
    void permitirObservadorConsultarMisTurnos() throws Exception {
        String correo = "observador@rinconsur.cl";

        when(turnoService.listarMisTurnos(correo))
            .thenReturn(List.of());

        mockMvc.perform(get("/api/turnos/mis-turnos")
            .with(jwt()
                .jwt(token -> token.subject(correo))
                .authorities(
                    new SimpleGrantedAuthority("ROLE_OBSERVADOR")
                )))
            .andExpect(status().isOk());

        verify(turnoService).listarMisTurnos(correo);
    }

    @Test
    void impedirObservadorAsignarTurnos() throws Exception {
        mockMvc.perform(post("/api/turnos")
            .with(jwt().authorities(
                new SimpleGrantedAuthority("ROLE_OBSERVADOR")
            )))
            .andExpect(status().isForbidden());
    }

    @Test
    void impedirObservadorDeshabilitarTurnos() throws Exception {
        mockMvc.perform(put("/api/turnos/1/deshabilitar")
            .with(jwt().authorities(
                new SimpleGrantedAuthority("ROLE_OBSERVADOR")
            )))
            .andExpect(status().isForbidden());
    }

    @Test
    void impedirSupervisorGuardarRegistros() throws Exception {
        mockMvc.perform(post("/api/registros")
            .with(jwt().authorities(
                new SimpleGrantedAuthority("ROLE_SUPERVISOR")
            )))
            .andExpect(status().isForbidden());
    }

    @Test
    void impedirAccesoConCambioContrasenaPendiente() throws Exception {
        mockMvc.perform(get("/api/registros")
            .with(jwt().authorities(
                new SimpleGrantedAuthority("ROLE_CAMBIO_CONTRASENA")
            )))
            .andExpect(status().isForbidden());
    }

    @Test
    void rechazarRutaNoPermitida() throws Exception {
        mockMvc.perform(get("/api/ruta-no-permitida")
            .with(jwt().authorities(
                new SimpleGrantedAuthority("ROLE_SUPERVISOR")
            )))
            .andExpect(status().isForbidden());
    }
}