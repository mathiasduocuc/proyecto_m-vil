package cl.rinconsur.gateway;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApiGatewayApplicationTest {

    @Test
    void crearAplicacion() {
        assertNotNull(new ApiGatewayApplication());
    }

    @Test
    void verificarAnotacion() {
        assertTrue(ApiGatewayApplication.class
            .isAnnotationPresent(SpringBootApplication.class));
    }

    @Test
    void ejecutarMetodoMain() {
        String[] args = {};

        try (MockedStatic<SpringApplication> spring =
                mockStatic(SpringApplication.class)) {

            ApiGatewayApplication.main(args);

            spring.verify(() ->
                SpringApplication.run(
                    ApiGatewayApplication.class, args
                )
            );
        }
    }
}