package cl.security.token.security;

import cl.security.token.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secretKey;

    public String generateToken(UserDetails userDetails, String rol) {
        Usuario usuario = (Usuario) userDetails;
        boolean pendiente = usuario.isCambioContrasenaPendiente();

        Map<String, Object> claims = new HashMap<>();
        claims.put("rol", pendiente ? "CAMBIO_CONTRASENA" : usuario.getRol());
        claims.put("usuarioId", usuario.getId());
        claims.put("versionToken", usuario.getVersionToken());
        claims.put("cambioContrasenaPendiente", pendiente);

        long ahora = System.currentTimeMillis();
        long duracion = pendiente
            ? 1000L * 60 * 15
            : 1000L * 60 * 60 * 8;

        return Jwts.builder()
            .claims(claims)
            .id(UUID.randomUUID().toString())
            .subject(usuario.getCorreo())
            .issuedAt(new Date(ahora))
            .expiration(new Date(ahora + duracion))
            .signWith(getSignInKey())
            .compact();
    }

    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public String extractRol(String token) {
        return extractClaim(token, claims ->
            claims.get("rol", String.class)
        );
    }

    public Long extractVersionToken(String token) {
        return extractClaim(token, claims ->
            claims.get("versionToken", Long.class)
        );
    }

    public boolean extractCambioContrasenaPendiente(String token) {
        return Boolean.TRUE.equals(
            extractClaim(token, claims ->
                claims.get("cambioContrasenaPendiente", Boolean.class)
            )
        );
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        if (!(userDetails instanceof Usuario usuario)) {
            return false;
        }

        Claims claims = extractAllClaims(token);

        Boolean pendiente = claims.get(
            "cambioContrasenaPendiente", Boolean.class
        );

        Long versionToken = claims.get("versionToken", Long.class);
        Long usuarioId = claims.get("usuarioId", Long.class);

        String rolEsperado = usuario.isCambioContrasenaPendiente()
            ? "CAMBIO_CONTRASENA"
            : usuario.getRol();

        return usuario.isActivo()
            && usuario.getCorreo().equals(claims.getSubject())
            && usuario.getId().equals(usuarioId)
            && versionToken != null
            && versionToken.equals(usuario.getVersionToken())
            && pendiente != null
            && pendiente == usuario.isCambioContrasenaPendiente()
            && rolEsperado.equals(claims.get("rol", String.class))
            && claims.getExpiration() != null
            && !claims.getExpiration().before(new Date());
    }

    public <T> T extractClaim(
        String token,
        Function<Claims, T> claimsResolver
    ) {
        Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
            .verifyWith(getSignInKey())
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    private SecretKey getSignInKey() {
        return Keys.hmacShaKeyFor(
            secretKey.getBytes(StandardCharsets.UTF_8)
        );
    }
}