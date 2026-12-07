package cl.security.token.dto;

import jakarta.validation.constraints.*;

public record CrearUsuarioRequest(
    @NotBlank @Size(max = 12) String rut,
    @NotBlank @Size(max = 100) String nombres,
    @NotBlank @Size(max = 100) String apellidos,
    @NotBlank @Email @Size(max = 255) String correo,
    @NotBlank @Pattern(regexp = "^(\\+56)?9[0-9]{8}$") String telefono,
    @NotBlank @Size(max = 255) String direccion,
    @NotBlank String rol
) {}