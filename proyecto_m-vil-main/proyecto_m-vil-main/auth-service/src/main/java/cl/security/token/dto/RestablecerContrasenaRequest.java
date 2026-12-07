package cl.security.token.dto;

import jakarta.validation.constraints.*;

public record RestablecerContrasenaRequest(
    @NotBlank @Email String correo,
    @NotBlank @Pattern(regexp = "[0-9]{6}") String codigo,
    @NotBlank String nuevaContrasena
) {}