package cl.security.token.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CorreoService {

    private final JavaMailSender mailSender;
    private final Environment environment;

    @Value("${spring.mail.username:}")
    private String remitente;

    public void enviarContrasenaTemporal(String correo, String contrasena) {
        enviarCorreo(
            correo,
            "Bienvenido a Rincon Sur",
            "Tu cuenta ha sido creada correctamente.\n\n"
            + "Correo: " + correo + "\n"
            + "Contrasena temporal: " + contrasena + "\n\n"
            + "Debes cambiar tu contrasena al iniciar sesion."
        );
    }

    public void enviarCodigoRecuperacion(String correo, String codigo) {
        enviarCorreo(
            correo,
            "Recuperacion de contrasena - Rincon Sur",
            "Tu codigo de recuperacion es: " + codigo + "\n\n"
            + "El codigo tiene una duracion de 10 minutos.\n"
            + "Si no solicitaste este codigo, ignora este mensaje."
        );
    }

    private void enviarCorreo(
        String destinatario,
        String asunto,
        String contenido
    ) {
        if (environment.acceptsProfiles(Profiles.of("demo"))) {
            System.out.println("\n========================================");
            System.out.println("NOTIFICACION DE RINCON SUR");
            System.out.println("========================================");
            System.out.println("Destinatario: " + destinatario);
            System.out.println("Asunto: " + asunto);
            System.out.println("----------------------------------------");
            System.out.println(contenido);
            System.out.println("========================================\n");
            return;
        }

        SimpleMailMessage mensaje = new SimpleMailMessage();
        mensaje.setFrom(remitente);
        mensaje.setTo(destinatario);
        mensaje.setSubject(asunto);
        mensaje.setText(contenido);

        mailSender.send(mensaje);
    }
}