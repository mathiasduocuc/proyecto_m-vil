package cl.rinconsur.usuarios.model;

public record UsuarioResponse(
    Long id,
    String rut,
    String nombres,
    String apellidos,
    String correo,
    String telefono,
    String direccion,
    String rol,
    Boolean activo,
    Boolean cambioContrasenaPendiente
) {
}