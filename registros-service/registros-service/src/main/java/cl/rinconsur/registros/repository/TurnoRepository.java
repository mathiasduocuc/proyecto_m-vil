package cl.rinconsur.registros.repository;

import cl.rinconsur.registros.model.Turno;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface TurnoRepository extends JpaRepository<Turno, Long> {

    List<Turno> findAllByOrderByFechaDescHoraInicioAsc();

    List<Turno> findByCorreoObservadorOrderByFechaDescHoraInicioAsc(
            String correoObservador);

    boolean existsByCorreoObservadorAndFechaAndActivoTrueAndHoraInicioLessThanAndHoraFinGreaterThan(
            String correoObservador,
            LocalDate fecha,
            LocalTime horaFin,
            LocalTime horaInicio);

    List<Turno> findByCorreoObservadorAndFechaAndActivoTrue(
            String correoObservador,
            LocalDate fecha);
}