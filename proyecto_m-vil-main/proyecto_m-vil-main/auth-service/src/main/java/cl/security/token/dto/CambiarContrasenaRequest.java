package cl.security.token.dto;

import jakarta.validation.constraints.NotBlank;

public record CambiarContrasenaRequest(
    @NotBlank String contrasenaActual,
    @NotBlank String nuevaContrasena
) {}
