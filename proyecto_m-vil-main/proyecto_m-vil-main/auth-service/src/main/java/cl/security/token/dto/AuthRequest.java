package cl.security.token.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AuthRequest(
    @NotBlank(message = "El correo es obligatorio")
    @Email(message = "El correo no es valido")
    String correo,
    @NotBlank(message = "La contrasena es obligatoria")
    String contrasena
) {}