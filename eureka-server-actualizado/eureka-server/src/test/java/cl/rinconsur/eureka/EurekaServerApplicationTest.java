package cl.rinconsur.eureka;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EurekaServerApplicationTest {

    @Test
    void crearAplicacion() {
        EurekaServerApplication aplicacion =
            new EurekaServerApplication();

        assertNotNull(aplicacion);
    }

    @Test
    void verificarAnotacionSpringBoot() {
        assertTrue(
            EurekaServerApplication.class
                .isAnnotationPresent(SpringBootApplication.class)
        );
    }

    @Test
    void verificarAnotacionEurekaServer() {
        assertTrue(
            EurekaServerApplication.class
                .isAnnotationPresent(EnableEurekaServer.class)
        );
    }

    @Test
    void ejecutarMetodoMain() {
        String[] args = {};

        try (MockedStatic<SpringApplication> spring =
                mockStatic(SpringApplication.class)) {

            EurekaServerApplication.main(args);

            spring.verify(() ->
                SpringApplication.run(
                    EurekaServerApplication.class, args
                )
            );
        }
    }
}