package cl.security.token.dto;

import jakarta.validation.constraints.*;

public record SolicitarCodigoRequest(
    @NotBlank @Email String correo
) {}