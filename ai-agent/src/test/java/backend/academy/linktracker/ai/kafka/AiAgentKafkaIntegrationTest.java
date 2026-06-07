package backend.academy.linktracker.ai.kafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import backend.academy.linktracker.ai.dto.ProcessedLinkUpdateDto;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

@Testcontainers
@SpringBootTest(
        properties = {
            "ai-agent.kafka.raw-topic=link.raw-updates-test",
            "ai-agent.kafka.processed-topic=link.processed-updates-test",
            "ai-agent.kafka.partitions=1",
            "ai-agent.kafka.replicas=1",
            "ai-agent.filtering.stop-words=spam,ads,promo",
            "ai-agent.filtering.excluded-authors=bot-user",
            "ai-agent.filtering.min-length=10",
            "ai-agent.summarization.threshold=30",
            "spring.kafka.consumer.group-id=ai-agent-test"
        })
class AiAgentKafkaIntegrationTest {
    private static final String RAW_TOPIC = "link.raw-updates-test";
    private static final String PROCESSED_TOPIC = "link.processed-updates-test";

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("apache/kafka-native:4.1.1"));

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @Test
    void shouldReceiveAndProcessCorrectMessage() {
        try (KafkaConsumer<String, ProcessedLinkUpdateDto> consumer = processedConsumer()) {
            consumer.subscribe(List.of(PROCESSED_TOPIC));

            rawProducer().send(RAW_TOPIC, "https://github.com/user/repo", """
                    {
                      "id": 123,
                      "chatId": 777,
                      "url": "https://github.com/user/repo",
                      "lastUpdate": 1704067200000,
                      "description": "This is a long valid update from GitHub issue body",
                      "author": "alice",
                      "tgChatIds": [777]
                    }
                    """);

            await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
                var records = consumer.poll(Duration.ofMillis(500));
                assertThat(records.count()).isGreaterThan(0);
                ProcessedLinkUpdateDto update = records.iterator().next().value();
                assertThat(update.id()).isEqualTo(123L);
                assertThat(update.chatId()).isEqualTo(777L);
                assertThat(update.description()).isEqualTo("This is a long valid update fr...");
                assertThat(update.priority()).isEqualTo("HIGH");
            });
        }
    }

    @Test
    void shouldIgnoreInvalidMessageWithoutCrashing() {
        rawProducer().send(RAW_TOPIC, "invalid", "{not-json");
        rawProducer().send(RAW_TOPIC, "invalid-structure", """
                {
                  "id": 124,
                  "description": "Message without required url and recipients",
                  "author": "alice"
                }
                """);

        try (KafkaConsumer<String, ProcessedLinkUpdateDto> consumer = processedConsumer()) {
            consumer.subscribe(List.of(PROCESSED_TOPIC));

            await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(
                            consumer.poll(Duration.ofMillis(300)).count())
                    .isZero());
        }
    }

    private KafkaTemplate<String, String> rawProducer() {
        Map<String, Object> properties = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class);
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(properties));
    }

    private KafkaConsumer<String, ProcessedLinkUpdateDto> processedConsumer() {
        Map<String, Object> properties = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG,
                "processed-test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest");
        return new KafkaConsumer<>(
                properties,
                new StringDeserializer(),
                new JacksonKafkaDeserializer<>(new ObjectMapper(), ProcessedLinkUpdateDto.class));
    }
}
