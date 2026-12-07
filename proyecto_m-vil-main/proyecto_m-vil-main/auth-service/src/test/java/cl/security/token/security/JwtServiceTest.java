package cl.security.token.security;

import cl.security.token.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtServiceTest {

    private JwtService jwtService;
    private Usuario usuario;

    private static final String SECRET =
        "123456789012345678901234567890123456789012345678";

    @BeforeEach
    void configurar() {
        jwtService = new JwtService();

        ReflectionTestUtils.setField(
            jwtService, "secretKey", SECRET
        );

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

    @Test
    void generarTokenCorrectamente() {
        String token = jwtService.generateToken(
            usuario, "OBSERVADOR"
        );

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals(3, token.split("\\.").length);
    }

    @Test
    void extraerCorreo() {
        String token = generarToken();

        assertEquals(
            usuario.getCorreo(),
            jwtService.extractUsername(token)
        );
    }

    @Test
    void extraerRolObservador() {
        String token = generarToken();

        assertEquals(
            "OBSERVADOR",
            jwtService.extractRol(token)
        );
    }

    @Test
    void extraerRolSupervisor() {
        usuario.setRol("SUPERVISOR");

        String token = generarToken();

        assertEquals(
            "SUPERVISOR",
            jwtService.extractRol(token)
        );
    }

    @Test
    void extraerVersionToken() {
        usuario.setVersionToken(3L);

        String token = generarToken();

        assertEquals(
            Long.valueOf(3),
            jwtService.extractVersionToken(token)
        );
    }

    @Test
    void tokenSinCambioPendiente() {
        String token = generarToken();

        assertFalse(
            jwtService.extractCambioContrasenaPendiente(token)
        );
    }

    @Test
    void tokenConCambioPendiente() {
        usuario.setCambioContrasenaPendiente(true);

        String token = generarToken();

        assertTrue(
            jwtService.extractCambioContrasenaPendiente(token)
        );

        assertEquals(
            "CAMBIO_CONTRASENA",
            jwtService.extractRol(token)
        );

        assertTrue(jwtService.isTokenValid(token, usuario));
    }

    @Test
    void validarTokenCorrecto() {
        assertTrue(
            jwtService.isTokenValid(generarToken(), usuario)
        );
    }

    @Test
    void rechazarUsuarioDeshabilitado() {
        String token = generarToken();

        usuario.setActivo(false);

        assertFalse(jwtService.isTokenValid(token, usuario));
    }

    @Test
    void rechazarCorreoDiferente() {
        String token = generarToken();

        usuario.setCorreo("otro@rinconsur.cl");

        assertFalse(jwtService.isTokenValid(token, usuario));
    }

    @Test
    void rechazarIdDiferente() {
        String token = generarToken();

        usuario.setId(2L);

        assertFalse(jwtService.isTokenValid(token, usuario));
    }

    @Test
    void rechazarVersionDiferente() {
        String token = generarToken();

        usuario.setVersionToken(1L);

        assertFalse(jwtService.isTokenValid(token, usuario));
    }

    @Test
    void rechazarCambioPendienteDiferente() {
        String token = generarToken();

        usuario.setCambioContrasenaPendiente(true);

        assertFalse(jwtService.isTokenValid(token, usuario));
    }

    @Test
    void rechazarRolDiferente() {
        String token = generarToken();

        usuario.setRol("SUPERVISOR");

        assertFalse(jwtService.isTokenValid(token, usuario));
    }

    @Test
    void rechazarUserDetailsIncorrecto() {
        UserDetails otroUsuario = mock(UserDetails.class);

        assertFalse(
            jwtService.isTokenValid(generarToken(), otroUsuario)
        );
    }

    @Test
    void rechazarTokenInvalido() {
        assertThrows(
            JwtException.class,
            () -> jwtService.extractUsername("token-invalido")
        );
    }

    @Test
    void rechazarTokenExpirado() {
        String token = Jwts.builder()
            .subject(usuario.getCorreo())
            .issuedAt(new Date(System.currentTimeMillis() - 60000))
            .expiration(new Date(System.currentTimeMillis() - 1000))
            .signWith(Keys.hmacShaKeyFor(
                SECRET.getBytes(StandardCharsets.UTF_8)
            ))
            .compact();

        assertThrows(
            ExpiredJwtException.class,
            () -> jwtService.isTokenValid(token, usuario)
        );
    }

    @Test
    void verificarDuracionTokenNormal() {
        String token = generarToken();

        Date inicio = jwtService.extractClaim(
            token, Claims::getIssuedAt
        );

        Date expiracion = jwtService.extractClaim(
            token, Claims::getExpiration
        );

        assertEquals(
            8L * 60 * 60 * 1000,
            expiracion.getTime() - inicio.getTime()
        );
    }

    @Test
    void verificarDuracionTokenPendiente() {
        usuario.setCambioContrasenaPendiente(true);

        String token = generarToken();

        Date inicio = jwtService.extractClaim(
            token, Claims::getIssuedAt
        );

        Date expiracion = jwtService.extractClaim(
            token, Claims::getExpiration
        );

        assertEquals(
            15L * 60 * 1000,
            expiracion.getTime() - inicio.getTime()
        );
    }

    @Test
    void generarTokensDiferentes() {
        assertNotEquals(generarToken(), generarToken());
    }

    @Test
    void rechazarTokenSinVersion() {
        Map<String, Object> claims = obtenerClaims();
        claims.remove("versionToken");

        String token = crearToken(claims);

        assertFalse(jwtService.isTokenValid(token, usuario));
    }

    @Test
    void rechazarTokenSinCambioPendiente() {
        Map<String, Object> claims = obtenerClaims();
        claims.remove("cambioContrasenaPendiente");

        String token = crearToken(claims);

        assertFalse(jwtService.isTokenValid(token, usuario));
    }

    @Test
    void rechazarTokenSinExpiracion() {
        String token = Jwts.builder()
            .claims(obtenerClaims())
            .subject(usuario.getCorreo())
            .signWith(Keys.hmacShaKeyFor(
                SECRET.getBytes(StandardCharsets.UTF_8)
            ))
            .compact();

        assertFalse(jwtService.isTokenValid(token, usuario));
    }

    @Test
    void extraerIdUsuario() {
        Long id = jwtService.extractClaim(
            generarToken(),
            claims -> claims.get("usuarioId", Long.class)
        );

        assertEquals(Long.valueOf(1), id);
    }

    private String generarToken() {
        return jwtService.generateToken(
            usuario, usuario.getRol()
        );
    }

    private Map<String, Object> obtenerClaims() {
        Map<String, Object> claims = new HashMap<>();

        claims.put("rol", usuario.getRol());
        claims.put("usuarioId", usuario.getId());
        claims.put("versionToken", usuario.getVersionToken());
        claims.put("cambioContrasenaPendiente", false);

        return claims;
    }

    private String crearToken(Map<String, Object> claims) {
        return Jwts.builder()
            .claims(claims)
            .subject(usuario.getCorreo())
            .issuedAt(new Date())
            .expiration(new Date(
                System.currentTimeMillis() + 60000
            ))
            .signWith(Keys.hmacShaKeyFor(
                SECRET.getBytes(StandardCharsets.UTF_8)
            ))
            .compact();
    }
}