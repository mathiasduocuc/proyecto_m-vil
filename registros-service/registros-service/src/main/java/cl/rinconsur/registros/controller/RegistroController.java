package cl.rinconsur.registros.controller;

import cl.rinconsur.registros.dto.RegistroRequest;
import cl.rinconsur.registros.model.Registro;
import cl.rinconsur.registros.model.Turno;
import cl.rinconsur.registros.service.RegistroService;
import cl.rinconsur.registros.service.TurnoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/registros")
public class RegistroController {

    private final RegistroService service;
    private final TurnoService turnoService;

    public RegistroController(
            RegistroService service,
            TurnoService turnoService) {
        this.service = service;
        this.turnoService = turnoService;
    }

    @PostMapping
    public ResponseEntity<Registro> guardar(
            @Valid @RequestBody RegistroRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        String correo = jwt.getSubject();

        Turno turno = turnoService.obtenerTurnoActual(correo);

        Registro registro = new Registro();

        registro.setAcceso(turno.getAcceso());
        registro.setClasificacion(request.clasificacion());
        registro.setRangoEtario(request.rangoEtario());
        registro.setTipoCompania(request.tipoCompania());
        registro.setComprasOtraTienda(request.comprasOtraTienda());
        registro.setObservador(correo);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(service.guardarRegistro(registro));
    }

    @GetMapping
    public List<Registro> listar() {
        return service.listarRegistros();
    }

    @GetMapping("/mis-registros")
    public List<Registro> listarMisRegistros(
            @AuthenticationPrincipal Jwt jwt) {

        return service.buscarPorObservador(jwt.getSubject());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Registro> buscarPorId(
            @PathVariable Long id) {

        return service.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                        ResponseEntity.notFound().build());
    }

    @GetMapping("/observador")
    public List<Registro> buscarPorObservador(
            @RequestParam String correo) {

        return service.buscarPorObservador(correo);
    }

    @GetMapping("/fecha")
    public List<Registro> buscarPorFecha(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha) {

        return service.buscarPorFecha(fecha);
    }

    @GetMapping("/acceso")
    public List<Registro> buscarPorAcceso(
            @RequestParam String acceso) {

        return service.buscarPorAcceso(acceso);
    }

    @GetMapping("/filtro")
    public List<Registro> filtrar(
            @RequestParam String correo,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha) {

        return service.buscarPorObservadorYFecha(
                correo,
                fecha
        );
    }
}