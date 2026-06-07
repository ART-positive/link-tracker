package backend.academy.linktracker.bot.integration;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.configuration.JacksonKafkaSerializer;
import backend.academy.linktracker.bot.dto.LinkUpdateDto;
import backend.academy.linktracker.bot.service.UpdateNotificationService;
import com.pengrad.telegrambot.TelegramBot;
import java.util.List;
import java.util.Map;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(
        properties = {
            "app.kafka.topic=link-updates-integration-test",
            "spring.kafka.consumer.group-id=scrapper-kafka-bot-test",
            "app.telegram.url=http://localhost:3001/bot",
            "app.telegram.token=test-token",
            "spring.main.allow-bean-definition-overriding=true"
        })
@Import(ScrapperKafkaBotIntegrationTest.TestConfig.class)
@Testcontainers(disabledWithoutDocker = true)
class ScrapperKafkaBotIntegrationTest {
    private static final String TOPIC = "link-updates-integration-test";

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("apache/kafka-native:4.1.1"));

    @Autowired
    private UpdateNotificationService notificationService;

    @BeforeAll
    static void createTopic() throws Exception {
        try (AdminClient adminClient =
                AdminClient.create(Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers()))) {
            adminClient
                    .createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1)))
                    .all()
                    .get();
        }
    }

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @Test
    void shouldDeliverUpdateFromScrapperToBotThroughKafka() {
        var update = new LinkUpdateDto(123L, "https://github.com/user/repo", 1704067200000L, "Issue created");

        producer().send(TOPIC, update);

        verify(notificationService, timeout(10_000)).notifyUser(update);
    }

    private KafkaTemplate<String, LinkUpdateDto> producer() {
        Map<String, Object> properties = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class);
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(
                properties, new StringSerializer(), new JacksonKafkaSerializer<>(new ObjectMapper())));
    }

    @TestConfiguration
    static class TestConfig {
        @Bean
        @Primary
        TelegramBot telegramBot() {
            return mock(TelegramBot.class);
        }

        @Bean
        @Primary
        UpdateNotificationService notificationService() {
            return mock(UpdateNotificationService.class);
        }
    }
}
