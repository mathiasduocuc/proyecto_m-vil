package cl.rinconsur.registros.service;

import cl.rinconsur.registros.dto.TurnoRequest;
import cl.rinconsur.registros.model.Turno;
import cl.rinconsur.registros.repository.TurnoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class TurnoService {

    private final TurnoRepository turnoRepository;

    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    @Transactional
    public Turno asignarTurno(TurnoRequest request) {

        String correo = request.correoObservador()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (!request.horaInicio().isBefore(request.horaFin())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La hora de inicio debe ser menor a la hora de termino"
            );
        }

        LocalDateTime inicio = LocalDateTime.of(
                request.fecha(),
                request.horaInicio()
        );

        if (inicio.isBefore(LocalDateTime.now(ZONA))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se pueden asignar turnos pasados"
            );
        }

        boolean existe = turnoRepository
                .existsByCorreoObservadorAndFechaAndActivoTrueAndHoraInicioLessThanAndHoraFinGreaterThan(
                        correo,
                        request.fecha(),
                        request.horaFin(),
                        request.horaInicio()
                );

        if (existe) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El observador ya tiene un turno en ese horario"
            );
        }

        Turno turno = new Turno();

        turno.setCorreoObservador(correo);
        turno.setAcceso(request.acceso());
        turno.setFecha(request.fecha());
        turno.setHoraInicio(request.horaInicio());
        turno.setHoraFin(request.horaFin());
        turno.setActivo(true);

        return turnoRepository.save(turno);
    }

    public List<Turno> listarTurnos() {
        return turnoRepository
                .findAllByOrderByFechaDescHoraInicioAsc();
    }

    public List<Turno> listarMisTurnos(String correo) {
        return turnoRepository
                .findByCorreoObservadorOrderByFechaDescHoraInicioAsc(
                        correo.trim().toLowerCase(Locale.ROOT)
                );
    }

    @Transactional
    public Turno deshabilitarTurno(Long id) {

        Turno turno = turnoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Turno no encontrado"
                ));

        turno.setActivo(false);

        return turnoRepository.save(turno);
    }

    public Turno obtenerTurnoActual(String correo) {

        LocalDate fecha = LocalDate.now(ZONA);
        LocalTime hora = LocalTime.now(ZONA);

        return turnoRepository
                .findByCorreoObservadorAndFechaAndActivoTrue(
                        correo.trim().toLowerCase(Locale.ROOT),
                        fecha
                )
                .stream()
                .filter(turno ->
                        !hora.isBefore(turno.getHoraInicio())
                        && hora.isBefore(turno.getHoraFin())
                )
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "No tienes un turno vigente"
                ));
    }
}