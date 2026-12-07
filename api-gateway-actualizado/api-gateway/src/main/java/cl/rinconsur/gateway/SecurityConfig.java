package cl.rinconsur.gateway;

import java.nio.charset.StandardCharsets;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;

@Configuration
public class SecurityConfig {

    @Bean
    ReactiveJwtDecoder jwtDecoder(@Value("${jwt.secret}") String secret) {
        return NimbusReactiveJwtDecoder
            .withSecretKey(new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA384"
            ))
            .macAlgorithm(MacAlgorithm.HS384)
            .build();
    }

    @Bean
    SecurityWebFilterChain security(ServerHttpSecurity http) {

        JwtGrantedAuthoritiesConverter roles =
            new JwtGrantedAuthoritiesConverter();

        roles.setAuthoritiesClaimName("rol");
        roles.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter =
            new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(roles);

        return http
            .csrf(c -> c.disable())
            .authorizeExchange(a -> a

                .pathMatchers(HttpMethod.POST,
                    "/api/auth/login",
                    "/api/auth/solicitar-codigo"
                ).permitAll()

                .pathMatchers(HttpMethod.PUT,
                    "/api/auth/restablecer-contrasena"
                ).permitAll()

                .pathMatchers(HttpMethod.PUT,
                    "/api/auth/cambiar-contrasena"
                ).hasAnyRole(
                    "SUPERVISOR",
                    "OBSERVADOR",
                    "CAMBIO_CONTRASENA"
                )

                .pathMatchers(HttpMethod.GET,
                    "/api/auth/perfil"
                ).hasAnyRole(
                    "SUPERVISOR",
                    "OBSERVADOR"
                )

                .pathMatchers(HttpMethod.GET,
                    "/api/auth/users"
                ).hasRole("SUPERVISOR")

                .pathMatchers(HttpMethod.POST,
                    "/api/auth/crear-usuario"
                ).hasRole("SUPERVISOR")

                .pathMatchers(HttpMethod.PUT,
                    "/api/auth/usuarios/**"
                ).hasRole("SUPERVISOR")

                .pathMatchers(
                    "/api/usuarios",
                    "/api/usuarios/**"
                ).hasRole("SUPERVISOR")

                .pathMatchers(HttpMethod.POST,
                    "/api/turnos"
                ).hasRole("SUPERVISOR")

                .pathMatchers(HttpMethod.GET,
                    "/api/turnos"
                ).hasRole("SUPERVISOR")

                .pathMatchers(HttpMethod.PUT,
                    "/api/turnos/*/deshabilitar"
                ).hasRole("SUPERVISOR")

                .pathMatchers(HttpMethod.GET,
                    "/api/turnos/mis-turnos",
                    "/api/turnos/actual"
                ).hasRole("OBSERVADOR")

                .pathMatchers(HttpMethod.POST,
                    "/api/registros"
                ).hasRole("OBSERVADOR")

                .pathMatchers(HttpMethod.GET,
                    "/api/registros/mis-registros"
                ).hasRole("OBSERVADOR")

                .pathMatchers(HttpMethod.GET,
                    "/api/registros",
                    "/api/registros/**"
                ).hasRole("SUPERVISOR")

                .pathMatchers(
                    "/api/estadisticas",
                    "/api/estadisticas/**"
                ).hasRole("SUPERVISOR")

                .anyExchange().denyAll()
            )
            .oauth2ResourceServer(o -> o.jwt(j ->
                j.jwtAuthenticationConverter(
                    new ReactiveJwtAuthenticationConverterAdapter(converter)
                )
            ))
            .build();
    }
}