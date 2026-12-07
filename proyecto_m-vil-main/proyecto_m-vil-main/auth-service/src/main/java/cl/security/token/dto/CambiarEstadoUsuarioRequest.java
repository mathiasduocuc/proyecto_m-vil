package cl.security.token.dto;

import jakarta.validation.constraints.NotNull;

public record CambiarEstadoUsuarioRequest(
    @NotNull Boolean activo
) {}