package dev.lydtech.tracking;

import dev.lydtech.tracking.health.KafkaHealthIndicator;
import dev.lydtech.tracking.test.config.ComposeTestSupport;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.ComposeContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(useMainMethod = SpringBootTest.UseMainMethod.ALWAYS)
@ActiveProfiles("docker")
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Slf4j
class TrackingApplicationIT {

    @Container
    static final ComposeContainer COMPOSE_CONTAINER = ComposeTestSupport.composeContainer(TrackingApplicationIT.class)
        .withExposedService(ComposeTestSupport.KAFKA_SERVICE, ComposeTestSupport.KAFKA_PORT, Wait.forHealthcheck())
        .withExposedService(ComposeTestSupport.WIREMOCK_SERVICE, ComposeTestSupport.WIREMOCK_PORT,
                Wait.forHttp("/actuator/health/readiness").forPort(ComposeTestSupport.WIREMOCK_PORT))
        .withExposedService(ComposeTestSupport.DISPATCH_SERVICE, ComposeTestSupport.DISPATCH_SERVICE_PORT,
                Wait.forHttp("/actuator/health/readiness").forPort(ComposeTestSupport.DISPATCH_SERVICE_PORT))
        .waitingFor(ComposeTestSupport.BUSYBOX_SERVICE, Wait.forHealthcheck());

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private KafkaHealthIndicator kafkaHealthIndicator;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        ComposeTestSupport.registerProperties(registry, COMPOSE_CONTAINER);
    }

    @Test
    void contextLoads() {
        log.info("Testing Spring Application {}", applicationContext.getApplicationName());
        assertAll(() -> assertNotNull(applicationContext),
                () -> assertEquals(Status.UP, kafkaHealthIndicator.health().getStatus()));
    }

}
