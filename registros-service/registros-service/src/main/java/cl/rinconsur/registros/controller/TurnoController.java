package cl.rinconsur.registros.controller;

import cl.rinconsur.registros.dto.TurnoRequest;
import cl.rinconsur.registros.model.Turno;
import cl.rinconsur.registros.service.TurnoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/turnos")
@RequiredArgsConstructor
public class TurnoController {

    private final TurnoService turnoService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Turno asignarTurno(
            @Valid @RequestBody TurnoRequest request) {
        return turnoService.asignarTurno(request);
    }

    @GetMapping
    public List<Turno> listarTurnos() {
        return turnoService.listarTurnos();
    }

    @GetMapping("/mis-turnos")
    public List<Turno> listarMisTurnos(
            @AuthenticationPrincipal Jwt jwt) {
        return turnoService.listarMisTurnos(jwt.getSubject());
    }

    @GetMapping("/actual")
    public Turno obtenerTurnoActual(
            @AuthenticationPrincipal Jwt jwt) {
        return turnoService.obtenerTurnoActual(jwt.getSubject());
    }

    @PutMapping("/{id}/deshabilitar")
    public Turno deshabilitarTurno(@PathVariable Long id) {
        return turnoService.deshabilitarTurno(id);
    }
}