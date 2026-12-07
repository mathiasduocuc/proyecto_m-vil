package cl.rinconsur.registros.service;

import cl.rinconsur.registros.model.Registro;
import cl.rinconsur.registros.model.Turno;
import cl.rinconsur.registros.repository.RegistroRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Locale;

@Service
public class RegistroService {

    private final RegistroRepository repository;
    private final TurnoService turnoService;

    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    public RegistroService(
            RegistroRepository repository,
            TurnoService turnoService) {
        this.repository = repository;
        this.turnoService = turnoService;
    }

    @Transactional
    public Registro guardarRegistro(Registro registro) {

        String correo = registro.getObservador()
                .trim()
                .toLowerCase(Locale.ROOT);

        Turno turno = turnoService.obtenerTurnoActual(correo);

        LocalDateTime ahora = LocalDateTime.now(ZONA);

        registro.setId(null);
        registro.setObservador(correo);
        registro.setAcceso(turno.getAcceso());
        registro.setFecha(ahora.toLocalDate());
        registro.setHora(ahora.toLocalTime().withNano(0));

        return repository.save(registro);
    }

    public List<Registro> listarRegistros() {
        return repository.findAll();
    }

    public Optional<Registro> buscarPorId(Long id) {
        return repository.findById(id);
    }

    public List<Registro> buscarPorObservador(String observador) {
        return repository.findByObservador(
                observador.trim().toLowerCase(Locale.ROOT)
        );
    }

    public List<Registro> buscarPorFecha(LocalDate fecha) {
        return repository.findByFecha(fecha);
    }

    public List<Registro> buscarPorAcceso(String acceso) {
        return repository.findByAcceso(acceso);
    }

    public List<Registro> buscarPorObservadorYFecha(
            String observador,
            LocalDate fecha) {

        return repository.findByObservadorAndFecha(
                observador.trim().toLowerCase(Locale.ROOT),
                fecha
        );
    }
}