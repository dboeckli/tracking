package dev.lydtech.tracking.config;

import dev.lydtech.tracking.test.config.ComposeTestSupport;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.ComposeContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Collection;
import java.util.concurrent.TimeUnit;

import static dev.lydtech.tracking.handler.DispatchTrackingHandler.DISPATCH_TRACKING_TOPIC;
import static dev.lydtech.tracking.handler.DispatchTrackingHandler.DISPATCH_TRACKING_TOPIC_GROUP;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("docker")
@Testcontainers
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Slf4j
class KafkaConfigIT {

    @Container
    static final ComposeContainer COMPOSE_CONTAINER = ComposeTestSupport.composeContainer(KafkaConfigIT.class)
        .withServices(ComposeTestSupport.KAFKA_SERVICE)
        .withExposedService(ComposeTestSupport.KAFKA_SERVICE, ComposeTestSupport.KAFKA_PORT, Wait.forHealthcheck());

    @Autowired
    private KafkaAdmin kafkaAdmin;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        ComposeTestSupport.registerProperties(registry, COMPOSE_CONTAINER);
    }

    @Test
    void shouldHaveRequiredTopics() {
        try (AdminClient adminClient = AdminClient.create(kafkaAdmin.getConfigurationProperties())) {
            await().atMost(30, TimeUnit.SECONDS).untilAsserted(() -> {
                ListTopicsResult topicsResult = adminClient.listTopics();
                Collection<TopicListing> topics = topicsResult.listings().get(5, TimeUnit.SECONDS);

                assertThat(topics).extracting(TopicListing::name).contains(DISPATCH_TRACKING_TOPIC);
            });

            await().atMost(30, TimeUnit.SECONDS).untilAsserted(() -> {
                ListGroupsResult listGroupsResul = adminClient.listGroups(new ListGroupsOptions().timeoutMs(1000));
                Collection<GroupListing> groups = listGroupsResul.all().get(5, TimeUnit.SECONDS);

                assertThat(groups).extracting(GroupListing::groupId).contains(DISPATCH_TRACKING_TOPIC_GROUP);
            });
        }
    }

}