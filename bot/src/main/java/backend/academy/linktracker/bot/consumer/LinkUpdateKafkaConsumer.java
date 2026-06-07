package backend.academy.linktracker.bot.consumer;

import backend.academy.linktracker.bot.dto.LinkUpdateDto;
import backend.academy.linktracker.bot.service.UpdateNotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class LinkUpdateKafkaConsumer {
    private final UpdateNotificationService notificationService;

    @KafkaListener(topics = "${app.kafka.topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void receive(@Valid LinkUpdateDto update) {
        log.atInfo()
                .setMessage("Kafka update received")
                .addKeyValue("chatId", update.chatId())
                .addKeyValue("url", update.url())
                .log();
        notificationService.notifyUser(update);
    }
}
