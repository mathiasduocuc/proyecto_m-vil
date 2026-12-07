package cl.security.token.security;

import cl.security.token.model.Usuario;
import cl.security.token.service.CustomUserDetailsService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getServletPath();
        String metodo = request.getMethod();

        return ("POST".equals(metodo)
            && ("/api/auth/login".equals(ruta)
            || "/api/auth/solicitar-codigo".equals(ruta)))
            || ("PUT".equals(metodo)
            && "/api/auth/restablecer-contrasena".equals(ruta))
            || "/swagger-ui.html".equals(ruta)
            || ruta.startsWith("/swagger-ui/")
            || "/v3/api-docs".equals(ruta)
            || ruta.startsWith("/v3/api-docs/");
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String jwt = authHeader.substring(7);

        try {
            String correo = jwtService.extractUsername(jwt);

            if (correo == null || correo.isBlank()) {
                response.sendError(401, "Token no valido");
                return;
            }

            UserDetails userDetails =
                userDetailsService.loadUserByUsername(correo);

            if (!(userDetails instanceof Usuario usuario)) {
                response.sendError(401, "Usuario no valido");
                return;
            }

            if (!usuario.isActivo()) {
                SecurityContextHolder.clearContext();
                response.sendError(403, "Cuenta deshabilitada");
                return;
            }

            if (!jwtService.isTokenValid(jwt, usuario)) {
                SecurityContextHolder.clearContext();
                response.sendError(401, "Token no valido");
                return;
            }

            boolean pendiente = usuario.isCambioContrasenaPendiente();

            if (pendiente) {
                boolean cambioPermitido =
                    "PUT".equals(request.getMethod())
                    && "/api/auth/cambiar-contrasena"
                        .equals(request.getServletPath());

                if (!cambioPermitido) {
                    SecurityContextHolder.clearContext();
                    response.sendError(403, "Debe cambiar su contrasena");
                    return;
                }
            }

            String rol = pendiente
                ? "CAMBIO_CONTRASENA"
                : usuario.getRol();

            UsernamePasswordAuthenticationToken authToken =
                new UsernamePasswordAuthenticationToken(
                    usuario,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + rol))
                );

            authToken.setDetails(
                new WebAuthenticationDetailsSource()
                    .buildDetails(request)
            );

            SecurityContextHolder.getContext()
                .setAuthentication(authToken);

        } catch (JwtException | IllegalArgumentException
                | UsernameNotFoundException e) {

            SecurityContextHolder.clearContext();
            response.sendError(401, "Token invalido o expirado");
            return;
        }

        filterChain.doFilter(request, response);
    }
}