package cl.security.token.controller;

import cl.security.token.dto.*;
import cl.security.token.model.Usuario;
import cl.security.token.repository.UsuarioRepository;
import cl.security.token.repository.RecuperacionContrasenaRepository;
import cl.security.token.security.JwtService;
import cl.security.token.service.UsuarioService;
import cl.security.token.service.RecuperacionContrasenaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UsuarioRepository usuarioRepository;
    private final RecuperacionContrasenaRepository recuperacionRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioService usuarioService;
    private final RecuperacionContrasenaService recuperacionService;

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthRequest request) {
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);

        try {
            Authentication autenticacion = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                    correo, request.contrasena()
                )
            );

            Usuario usuario = (Usuario) autenticacion.getPrincipal();

            if (!usuario.isActivo()) {
                return ResponseEntity.status(401)
                    .body(Map.of("mensaje", "Credenciales incorrectas"));
            }

            String token = jwtService.generateToken(
                usuario, usuario.getRol()
            );

            return ResponseEntity.ok(new AuthResponse(
                token,
                usuario.getRol(),
                usuario.getCorreo(),
                usuario.isCambioContrasenaPendiente()
            ));

        } catch (AuthenticationException e) {
            return ResponseEntity.status(401)
                .body(Map.of("mensaje", "Credenciales incorrectas"));
        }
    }

    @GetMapping("/perfil")
    @PreAuthorize("hasAnyRole('SUPERVISOR', 'OBSERVADOR')")
    public ResponseEntity<?> obtenerPerfil(Authentication authentication) {

        Usuario usuario = usuarioRepository
            .findByCorreo(authentication.getName())
            .orElse(null);

        if (usuario == null || !usuario.isActivo()
            || usuario.isCambioContrasenaPendiente()) {
            return ResponseEntity.status(403)
                .body(Map.of("mensaje", "Acceso denegado"));
        }

        return ResponseEntity.ok(new PerfilResponse(
            usuario.getId(),
            usuario.getRut(),
            usuario.getNombres(),
            usuario.getApellidos(),
            usuario.getCorreo(),
            usuario.getTelefono(),
            usuario.getDireccion(),
            usuario.getRol()
        ));
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<?> getAllUsers() {
        return ResponseEntity.ok(usuarioService.listarUsuarios());
    }

    @PostMapping("/crear-usuario")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<?> crearUsuario(
        @Valid @RequestBody CrearUsuarioRequest request
    ) {
        usuarioService.crearUsuario(request);

        return ResponseEntity.status(201)
            .body(Map.of("mensaje", "Usuario creado correctamente"));
    }

    @PutMapping("/usuarios/{id}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<?> actualizarUsuario(
        @PathVariable Long id,
        @Valid @RequestBody ActualizarUsuarioRequest request
    ) {
        usuarioService.actualizarUsuario(id, request);

        return ResponseEntity.ok(Map.of(
            "mensaje", "Usuario actualizado correctamente"
        ));
    }

    @PutMapping("/usuarios/{id}/estado")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<?> cambiarEstado(
        @PathVariable Long id,
        @Valid @RequestBody CambiarEstadoUsuarioRequest request
    ) {
        usuarioService.cambiarEstado(id, request.activo());

        String mensaje = request.activo()
            ? "Usuario habilitado correctamente"
            : "Usuario deshabilitado correctamente";

        return ResponseEntity.ok(Map.of("mensaje", mensaje));
    }

    @PostMapping("/solicitar-codigo")
    public ResponseEntity<?> solicitarCodigo(
        @Valid @RequestBody SolicitarCodigoRequest request
    ) {
        recuperacionService.solicitarCodigo(
            request.correo().trim().toLowerCase(Locale.ROOT)
        );

        return ResponseEntity.ok(Map.of(
            "mensaje",
            "Si el correo esta registrado, recibiras un codigo"
        ));
    }

    @PutMapping("/restablecer-contrasena")
    public ResponseEntity<?> restablecerContrasena(
        @Valid @RequestBody RestablecerContrasenaRequest request
    ) {
        boolean resultado = recuperacionService.restablecerContrasena(
            request.correo().trim().toLowerCase(Locale.ROOT),
            request.codigo(),
            request.nuevaContrasena()
        );

        if (!resultado) {
            return ResponseEntity.badRequest().body(Map.of(
                "mensaje", "Codigo o contrasena no validos"
            ));
        }

        return ResponseEntity.ok(Map.of(
            "mensaje", "Contrasena restablecida correctamente"
        ));
    }

    @PutMapping("/cambiar-contrasena")
    @PreAuthorize("isAuthenticated()")
    @Transactional
    public ResponseEntity<?> cambiarContrasena(
        Authentication authentication,
        @Valid @RequestBody CambiarContrasenaRequest request
    ) {
        Usuario usuario = usuarioRepository
            .buscarCorreoConBloqueo(authentication.getName())
            .orElse(null);

        if (usuario == null || !usuario.isActivo()) {
            return ResponseEntity.status(403)
                .body(Map.of("mensaje", "Acceso denegado"));
        }

        if (!(authentication.getPrincipal() instanceof Usuario autenticado)
            || !usuario.getVersionToken().equals(autenticado.getVersionToken())) {
            return ResponseEntity.status(401)
                .body(Map.of("mensaje", "Sesion no valida"));
        }

        if (!passwordEncoder.matches(
            request.contrasenaActual(), usuario.getContrasena()
        )) {
            return ResponseEntity.badRequest().body(Map.of(
                "mensaje", "La contrasena actual es incorrecta"
            ));
        }

        if (!recuperacionService.validarContrasena(
            request.nuevaContrasena()
        )) {
            return ResponseEntity.badRequest().body(Map.of(
                "mensaje", "La contrasena no cumple las reglas de seguridad"
            ));
        }

        if (passwordEncoder.matches(
            request.nuevaContrasena(), usuario.getContrasena()
        )) {
            return ResponseEntity.badRequest().body(Map.of(
                "mensaje", "La nueva contrasena debe ser diferente"
            ));
        }

        usuario.setContrasena(
            passwordEncoder.encode(request.nuevaContrasena())
        );

        usuario.setCambioContrasenaPendiente(false);
        usuario.incrementarVersionToken();

        var recuperaciones = recuperacionRepository
            .findByUsuarioIdAndUtilizadoFalse(usuario.getId());

        recuperaciones.forEach(r -> r.setUtilizado(true));

        recuperacionRepository.saveAll(recuperaciones);
        usuarioRepository.save(usuario);

        return ResponseEntity.ok(Map.of(
            "mensaje", "Contrasena actualizada correctamente"
        ));
    }
}