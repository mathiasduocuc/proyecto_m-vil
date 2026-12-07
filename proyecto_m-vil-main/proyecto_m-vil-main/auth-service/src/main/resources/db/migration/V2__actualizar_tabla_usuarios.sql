ALTER TABLE usuarios
    ADD COLUMN rut VARCHAR(12),
    ADD COLUMN nombres VARCHAR(100),
    ADD COLUMN apellidos VARCHAR(100),
    ADD COLUMN telefono VARCHAR(20),
    ADD COLUMN direccion VARCHAR(255),
    ADD COLUMN cambio_contrasena_pendiente BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT uk_usuarios_rut UNIQUE (rut);