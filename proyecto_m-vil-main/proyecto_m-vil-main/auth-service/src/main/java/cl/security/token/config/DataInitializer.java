package cl.security.token.config;

import cl.security.token.model.Usuario;
import cl.security.token.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import cl.security.token.service.RecuperacionContrasenaService;

@Configuration
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final RecuperacionContrasenaService recuperacionService;

    @Value("${app.supervisor.password:}")
    private String claveSupervisor;

    @Value("${app.observador.password:}")
    private String claveObservador;

    @Override
    public void run(String... args) {
        crearUsuario(
            "supervisor@rinconsur.cl",
            "Supervisor",
            "SUPERVISOR",
            claveSupervisor
        );

        crearUsuario(
            "observador@rinconsur.cl",
            "Observador",
            "OBSERVADOR",
            claveObservador
        );
    }

    private void crearUsuario(
        String correo,
        String nombre,
        String rol,
        String contrasena
    ) {
        if (usuarioRepository.existsByCorreo(correo)) {
            return;
        }

        if (contrasena == null || contrasena.isBlank()) {
            return;
        }

        if (!recuperacionService.validarContrasena(contrasena)) {
            throw new IllegalStateException(
                "La contrasena inicial no cumple las reglas de seguridad"
            );
        }

        Usuario usuario = Usuario.builder()
            .nombres(nombre)
            .apellidos("Rincon Sur")
            .correo(correo)
            .contrasena(passwordEncoder.encode(contrasena))
            .rol(rol)
            .activo(true)
            .cambioContrasenaPendiente(true)
            .build();

        usuarioRepository.save(usuario);

        System.out.println("Usuario inicial creado: " + correo);
    }
}