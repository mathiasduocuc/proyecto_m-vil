package cl.rinconsur.registros.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;

public record TurnoRequest(

    @NotBlank
    @Email
    @Size(max = 255)
    String correoObservador,

    @NotBlank
    @Pattern(regexp = "A[1-4]")
    String acceso,

    @NotNull
    @FutureOrPresent
    LocalDate fecha,

    @NotNull
    LocalTime horaInicio,

    @NotNull
    LocalTime horaFin
) {
}