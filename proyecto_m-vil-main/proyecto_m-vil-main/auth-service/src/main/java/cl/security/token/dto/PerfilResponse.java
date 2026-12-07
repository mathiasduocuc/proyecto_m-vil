package cl.security.token.dto;

public record PerfilResponse(
    Long id,
    String rut,
    String nombres,
    String apellidos,
    String correo,
    String telefono,
    String direccion,
    String rol
) {
}