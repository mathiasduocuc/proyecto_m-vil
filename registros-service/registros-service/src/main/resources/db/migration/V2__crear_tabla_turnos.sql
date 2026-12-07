CREATE TABLE turnos (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    correo_observador VARCHAR(255) NOT NULL,
    acceso VARCHAR(10) NOT NULL,
    fecha DATE NOT NULL,
    hora_inicio TIME NOT NULL,
    hora_fin TIME NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_turno_acceso CHECK (acceso IN ('A1', 'A2', 'A3', 'A4')),
    CONSTRAINT chk_turno_horario CHECK (hora_inicio < hora_fin),
    INDEX idx_turno_observador_fecha (correo_observador, fecha)
);