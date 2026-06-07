package backend.academy.linktracker.scrapper.properties;

import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app", name = "message-transport", havingValue = "KAFKA", matchIfMissing = true)
public class KafkaTopicConfig {
    private final KafkaNotificationProperties properties;

    @Bean
    public NewTopic linkUpdatesTopic() {
        return TopicBuilder.name(properties.getTopic())
                .partitions(3)
                .replicas(3)
                .build();
    }
}
