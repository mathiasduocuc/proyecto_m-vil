package cl.security.token.service;

import cl.security.token.model.Usuario;
import cl.security.token.model.RecuperacionContrasena;
import cl.security.token.repository.UsuarioRepository;
import cl.security.token.repository.RecuperacionContrasenaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class RecuperacionContrasenaService {

    private final UsuarioRepository usuarioRepository;
    private final RecuperacionContrasenaRepository recuperacionRepository;
    private final PasswordEncoder passwordEncoder;
    private final CorreoService correoService;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public void solicitarCodigo(String correo) {
        Usuario usuario = usuarioRepository
            .buscarCorreoConBloqueo(
                correo.trim().toLowerCase(Locale.ROOT)
            )
            .orElse(null);

        if (usuario == null || !usuario.isActivo()) {
            return;
        }

        LocalDateTime ahora = LocalDateTime.now();

        boolean solicitudReciente = recuperacionRepository
            .findFirstByUsuarioIdOrderByIdDesc(usuario.getId())
            .map(r -> r.getFechaCreacion().plusMinutes(1).isAfter(ahora))
            .orElse(false);

        if (solicitudReciente) {
            return;
        }

        var anteriores = recuperacionRepository
            .findByUsuarioIdAndUtilizadoFalse(usuario.getId());

        anteriores.forEach(r -> r.setUtilizado(true));
        recuperacionRepository.saveAll(anteriores);

        String codigo = String.format(
            Locale.ROOT, "%06d", random.nextInt(1000000)
        );

        RecuperacionContrasena recuperacion =
            RecuperacionContrasena.builder()
                .usuario(usuario)
                .codigoHash(passwordEncoder.encode(codigo))
                .fechaCreacion(ahora)
                .fechaExpiracion(ahora.plusMinutes(10))
                .utilizado(false)
                .intentos(0)
                .build();

        recuperacionRepository.saveAndFlush(recuperacion);

        correoService.enviarCodigoRecuperacion(
            usuario.getCorreo(), codigo
        );
    }

    @Transactional
    public boolean restablecerContrasena(
        String correo,
        String codigo,
        String nuevaContrasena
    ) {
        if (!validarContrasena(nuevaContrasena)) {
            return false;
        }

        if (codigo == null || !codigo.matches("[0-9]{6}")) {
            return false;
        }

        Usuario usuario = usuarioRepository
            .buscarCorreoConBloqueo(
                correo.trim().toLowerCase(Locale.ROOT)
            )
            .orElse(null);

        if (usuario == null || !usuario.isActivo()) {
            return false;
        }

        RecuperacionContrasena recuperacion =
            recuperacionRepository
                .findFirstByUsuarioIdAndUtilizadoFalseOrderByIdDesc(
                    usuario.getId()
                )
                .orElse(null);

        if (recuperacion == null) {
            return false;
        }

        if (!recuperacion.getFechaExpiracion()
                .isAfter(LocalDateTime.now())
                || recuperacion.getIntentos() >= 5) {

            recuperacion.setUtilizado(true);
            recuperacionRepository.save(recuperacion);
            return false;
        }

        if (!passwordEncoder.matches(
                codigo, recuperacion.getCodigoHash())) {

            recuperacion.setIntentos(
                recuperacion.getIntentos() + 1
            );

            if (recuperacion.getIntentos() >= 5) {
                recuperacion.setUtilizado(true);
            }

            recuperacionRepository.save(recuperacion);
            return false;
        }

        if (passwordEncoder.matches(
                nuevaContrasena, usuario.getContrasena())) {
            return false;
        }

        usuario.setContrasena(
            passwordEncoder.encode(nuevaContrasena)
        );

        usuario.setCambioContrasenaPendiente(false);
        usuario.incrementarVersionToken();

        usuarioRepository.save(usuario);

        var recuperaciones = recuperacionRepository
            .findByUsuarioIdAndUtilizadoFalse(usuario.getId());

        recuperaciones.forEach(r -> r.setUtilizado(true));
        recuperacionRepository.saveAll(recuperaciones);

        return true;
    }

    public boolean validarContrasena(String contrasena) {
        return contrasena != null
            && contrasena.length() >= 8
            && contrasena.getBytes(StandardCharsets.UTF_8).length <= 72
            && contrasena.matches(".*[A-Z].*")
            && contrasena.matches(".*[a-z].*")
            && contrasena.matches(".*[0-9].*")
            && contrasena.matches(".*[^a-zA-Z0-9\\s].*");
    }
}