package cl.rinconsur.estadisticas.service;

import cl.rinconsur.estadisticas.dto.RegistroDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EstadisticasServiceTest {

    private EstadisticasService service;
    private final String token = "token-prueba";
    private final LocalDate fecha = LocalDate.of(2026, 12, 6);

    @BeforeEach
    void configurar() {
        service = spy(new EstadisticasService("http://localhost:8085"));
    }

    private RegistroDto crearRegistro(
        String acceso,
        String clasificacion,
        String rango,
        String compania,
        boolean compras,
        LocalDate fechaRegistro
    ) {
        RegistroDto registro = mock(RegistroDto.class);
        when(registro.acceso()).thenReturn(acceso);
        when(registro.clasificacion()).thenReturn(clasificacion);
        when(registro.rangoEtario()).thenReturn(rango);
        when(registro.tipoCompania()).thenReturn(compania);
        when(registro.comprasOtraTienda()).thenReturn(compras);
        when(registro.fecha()).thenReturn(fechaRegistro);
        return registro;
    }

    @Test
    void calcularTotalClientes() {
        RegistroDto registro = crearRegistro(
            "A1", "Visita", "Joven", "Solo", true, fecha
        );

        doReturn(List.of(registro, registro))
            .when(service).obtenerRegistros(token);

        Map<String, Object> resultado =
            service.obtenerResumen(token, null);

        assertEquals(2, resultado.get("totalClientes"));
    }

    @Test
    void calcularEstadisticasPorAcceso() {
        RegistroDto primero = crearRegistro(
            "A1", "Visita", "Joven", "Solo", true, fecha
        );

        RegistroDto segundo = crearRegistro(
            "A2", "Compra", "Adulto", "Grupo", false, fecha
        );

        doReturn(List.of(primero, segundo))
            .when(service).obtenerRegistros(token);

        Map<String, Object> resultado =
            service.obtenerResumen(token, null);

        assertEquals(
            Map.of("A1", 1L, "A2", 1L),
            resultado.get("porAcceso")
        );
    }

    @Test
    void calcularEstadisticasPorClasificacion() {
        RegistroDto registro = crearRegistro(
            "A1", "Visita", "Joven", "Solo", false, fecha
        );

        doReturn(List.of(registro, registro))
            .when(service).obtenerRegistros(token);

        Map<String, Object> resultado =
            service.obtenerResumen(token, null);

        assertEquals(
            Map.of("Visita", 2L),
            resultado.get("porClasificacion")
        );
    }

    @Test
    void calcularEstadisticasPorRangoEtario() {
        RegistroDto registro = crearRegistro(
            "A1", "Visita", "Adulto", "Solo", false, fecha
        );

        doReturn(List.of(registro))
            .when(service).obtenerRegistros(token);

        Map<String, Object> resultado =
            service.obtenerResumen(token, null);

        assertEquals(
            Map.of("Adulto", 1L),
            resultado.get("porRangoEtario")
        );
    }

    @Test
    void calcularEstadisticasPorCompania() {
        RegistroDto registro = crearRegistro(
            "A1", "Visita", "Joven", "Grupo", false, fecha
        );

        doReturn(List.of(registro))
            .when(service).obtenerRegistros(token);

        Map<String, Object> resultado =
            service.obtenerResumen(token, null);

        assertEquals(
            Map.of("Grupo", 1L),
            resultado.get("porTipoCompania")
        );
    }

    @Test
    void calcularEstadisticasPorFecha() {
        RegistroDto registro = crearRegistro(
            "A1", "Visita", "Joven", "Solo", true, fecha
        );

        doReturn(List.of(registro))
            .when(service).obtenerRegistros(token);

        Map<String, Object> resultado =
            service.obtenerResumen(token, null);

        assertEquals(
            Map.of("2026-12-06", 1L),
            resultado.get("porFecha")
        );
    }

    @Test
    void calcularPorcentajeCompras() {
        RegistroDto primero = crearRegistro(
            "A1", "Visita", "Joven", "Solo", true, fecha
        );

        RegistroDto segundo = crearRegistro(
            "A2", "Visita", "Adulto", "Grupo", false, fecha
        );

        doReturn(List.of(primero, segundo, segundo))
            .when(service).obtenerRegistros(token);

        Map<String, Object> resultado =
            service.obtenerResumen(token, null);

        assertEquals(
            1L, resultado.get("comprasOtraTienda")
        );

        assertEquals(
            2L, resultado.get("sinComprasOtraTienda")
        );

        assertEquals(
            33.33, resultado.get("porcentajeComprasOtraTienda")
        );
    }

    @Test
    void filtrarRegistrosPorFecha() {
        RegistroDto primero = crearRegistro(
            "A1", "Visita", "Joven", "Solo", true, fecha
        );

        RegistroDto segundo = crearRegistro(
            "A2", "Compra", "Adulto", "Grupo", false,
            fecha.minusDays(1)
        );

        doReturn(List.of(primero, segundo))
            .when(service).obtenerRegistros(token);

        Map<String, Object> resultado =
            service.obtenerResumen(token, fecha);

        assertEquals(1, resultado.get("totalClientes"));

        assertEquals(
            Map.of("A1", 1L),
            resultado.get("porAcceso")
        );
    }

    @Test
    void calcularResumenSinRegistros() {
        doReturn(List.of())
            .when(service).obtenerRegistros(token);

        Map<String, Object> resultado =
            service.obtenerResumen(token, null);

        assertEquals(0, resultado.get("totalClientes"));
        assertEquals(0L, resultado.get("comprasOtraTienda"));
        assertEquals(0L, resultado.get("sinComprasOtraTienda"));
        assertEquals(0.0, resultado.get("porcentajeComprasOtraTienda"));
        assertEquals(Map.of(), resultado.get("porAcceso"));
    }

    @Test
    void filtrarFechaSinResultados() {
        RegistroDto registro = crearRegistro(
            "A1", "Visita", "Joven", "Solo", true, fecha
        );

        doReturn(List.of(registro))
            .when(service).obtenerRegistros(token);

        Map<String, Object> resultado =
            service.obtenerResumen(token, fecha.plusDays(1));

        assertEquals(0, resultado.get("totalClientes"));
        assertEquals(0.0, resultado.get("porcentajeComprasOtraTienda"));
    }

    @Test
    void manejarErrorComunicacion() {
        EstadisticasService servicio =
            new EstadisticasService("http://127.0.0.1:0");

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> servicio.obtenerRegistros(token)
        );

        assertEquals(
            HttpStatus.BAD_GATEWAY,
            excepcion.getStatusCode()
        );

        assertEquals(
            "No se pudo consultar registros-service",
            excepcion.getReason()
        );
    }
}