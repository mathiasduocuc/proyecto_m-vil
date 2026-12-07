package cl.rinconsur.usuarios.service;

import cl.rinconsur.usuarios.model.UsuarioResponse;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class UsuarioServiceTest {

    private HttpServer servidor;
    private UsuarioService service;
    private final String token = "token-prueba";

    @BeforeEach
    void configurar() throws Exception {
        servidor = HttpServer.create(
            new InetSocketAddress("127.0.0.1", 0), 0
        );

        servidor.start();

        service = new UsuarioService(
            "http://127.0.0.1:" + servidor.getAddress().getPort()
        );
    }

    @AfterEach
    void cerrarServidor() {
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    private void configurarRespuesta(int estado, String contenido) {
        servidor.createContext("/api/auth/users", exchange -> {
            byte[] respuesta = contenido.getBytes(
                StandardCharsets.UTF_8
            );

            exchange.getResponseHeaders().set(
                "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(
                estado, respuesta.length
            );

            exchange.getResponseBody().write(respuesta);
            exchange.close();
        });
    }

    @Test
    void listarUsuariosCorrectamente() {
        configurarRespuesta(200, "[]");

        List<UsuarioResponse> resultado =
            service.listarUsuarios(token);

        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    void manejarUsuarioNoAutorizado() {
        configurarRespuesta(401, "{}");

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.listarUsuarios(token)
        );

        assertEquals(
            HttpStatus.UNAUTHORIZED,
            excepcion.getStatusCode()
        );
    }

    @Test
    void manejarAccesoProhibido() {
        configurarRespuesta(403, "{}");

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.listarUsuarios(token)
        );

        assertEquals(
            HttpStatus.FORBIDDEN,
            excepcion.getStatusCode()
        );
    }

    @Test
    void manejarErrorServidor() {
        configurarRespuesta(500, "{}");

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.listarUsuarios(token)
        );

        assertEquals(
            HttpStatus.BAD_GATEWAY,
            excepcion.getStatusCode()
        );
    }

    @Test
    void manejarServicioNoDisponible() {
        servidor.stop(0);
        servidor = null;

        ResponseStatusException excepcion = assertThrows(
            ResponseStatusException.class,
            () -> service.listarUsuarios(token)
        );

        assertEquals(
            HttpStatus.SERVICE_UNAVAILABLE,
            excepcion.getStatusCode()
        );

        assertEquals(
            "Servicio de autenticacion no disponible",
            excepcion.getReason()
        );
    }

    @Test
    void enviarTokenCorrectamente() {
        servidor.createContext("/api/auth/users", exchange -> {
            String autorizacion = exchange.getRequestHeaders()
                .getFirst("Authorization");

            boolean valido = ("Bearer " + token)
                .equals(autorizacion);

            byte[] respuesta = "[]".getBytes(
                StandardCharsets.UTF_8
            );

            exchange.getResponseHeaders().set(
                "Content-Type", "application/json"
            );

            exchange.sendResponseHeaders(
                valido ? 200 : 401,
                respuesta.length
            );

            exchange.getResponseBody().write(respuesta);
            exchange.close();
        });

        assertNotNull(service.listarUsuarios(token));
    }
}