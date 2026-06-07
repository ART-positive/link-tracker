package backend.academy.linktracker.scrapper.service.notification;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.dto.LinkUpdateDto;
import backend.academy.linktracker.scrapper.properties.JacksonKafkaDeserializer;
import backend.academy.linktracker.scrapper.properties.JacksonKafkaSerializer;
import backend.academy.linktracker.scrapper.properties.KafkaNotificationProperties;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

@Testcontainers(disabledWithoutDocker = true)
class KafkaMessageSenderTest {
    private static final String TOPIC = "link-updates-scrapper-test";

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("apache/kafka-native:4.1.1"));

    @Test
    void shouldSendLinkUpdateToKafka() throws Exception {
        createTopic();
        KafkaMessageSender sender = new KafkaMessageSender(kafkaTemplate(), kafkaProperties());
        LinkUpdateDto update = new LinkUpdateDto(123L, "https://github.com/user/repo", 1704067200000L, "Issue created");

        sender.send(update);

        try (KafkaConsumer<String, LinkUpdateDto> consumer = kafkaConsumer()) {
            consumer.subscribe(List.of(TOPIC));
            var records = consumer.poll(Duration.ofSeconds(10));

            assertThat(records).hasSize(1);
            LinkUpdateDto received = records.iterator().next().value();
            assertThat(received).isEqualTo(update);
        }
    }

    private void createTopic() throws Exception {
        try (AdminClient adminClient =
                AdminClient.create(Map.of(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers()))) {
            adminClient
                    .createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1)))
                    .all()
                    .get();
        }
    }

    private KafkaTemplate<String, LinkUpdateDto> kafkaTemplate() {
        Map<String, Object> properties = Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class);
        return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(
                properties, new StringSerializer(), new JacksonKafkaSerializer<>(new ObjectMapper())));
    }

    private KafkaConsumer<String, LinkUpdateDto> kafkaConsumer() {
        Map<String, Object> properties = Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers(),
                ConsumerConfig.GROUP_ID_CONFIG,
                "scrapper-test-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG,
                "earliest");
        return new KafkaConsumer<>(
                properties,
                new StringDeserializer(),
                new JacksonKafkaDeserializer<>(new ObjectMapper(), LinkUpdateDto.class));
    }

    private KafkaNotificationProperties kafkaProperties() {
        KafkaNotificationProperties properties = new KafkaNotificationProperties();
        properties.setTopic(TOPIC);
        return properties;
    }
}
