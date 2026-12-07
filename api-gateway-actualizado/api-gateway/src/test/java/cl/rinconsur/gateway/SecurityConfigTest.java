package cl.rinconsur.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

import static org.junit.jupiter.api.Assertions.*;

class SecurityConfigTest {

    private final SecurityConfig config = new SecurityConfig();

    private final String secret =
        "012345678901234567890123456789012345678901234567";

    @Test
    void crearConfiguracion() {
        assertNotNull(config);
    }

    @Test
    void crearJwtDecoder() {
        ReactiveJwtDecoder decoder = config.jwtDecoder(secret);

        assertNotNull(decoder);
    }

    @Test
    void configurarSeguridad() {
        ServerHttpSecurity http = ServerHttpSecurity.http();

        http.oauth2ResourceServer(o ->
            o.jwt(j -> j.jwtDecoder(config.jwtDecoder(secret)))
        );

        SecurityWebFilterChain chain = config.security(http);

        assertNotNull(chain);
    }
}