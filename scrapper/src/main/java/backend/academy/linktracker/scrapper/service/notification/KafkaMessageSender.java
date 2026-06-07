package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.dto.LinkUpdateDto;
import backend.academy.linktracker.scrapper.properties.KafkaNotificationProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "app", name = "message-transport", havingValue = "KAFKA", matchIfMissing = true)
public class KafkaMessageSender implements MessageSender {
    private final KafkaTemplate<String, LinkUpdateDto> kafkaTemplate;
    private final KafkaNotificationProperties properties;

    @Override
    public void send(LinkUpdateDto update) {
        kafkaTemplate.send(properties.getTopic(), update.url(), update);
        log.atInfo()
                .setMessage("Kafka notification sent")
                .addKeyValue("topic", properties.getTopic())
                .addKeyValue("chatId", update.chatId())
                .addKeyValue("url", update.url())
                .log();
    }
}
