package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.client.ReliableHttpExecutor;
import backend.academy.linktracker.scrapper.dto.LinkUpdateDto;
import backend.academy.linktracker.scrapper.properties.BotProperties;
import backend.academy.linktracker.scrapper.properties.KafkaNotificationProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "app", name = "message-transport", havingValue = "HTTP")
public class HttpMessageSender implements MessageSender {
    private final RestTemplate restTemplate;
    private final BotProperties botProperties;
    private final KafkaTemplate<String, LinkUpdateDto> kafkaTemplate;
    private final KafkaNotificationProperties kafkaProperties;
    private final ReliableHttpExecutor httpExecutor;

    @Override
    public void send(LinkUpdateDto update) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        try {
            httpExecutor.execute(
                    "bot-notification",
                    () -> restTemplate.postForEntity(
                            botProperties.getUpdatesUrl(), new HttpEntity<>(update, headers), Void.class));

            log.atInfo()
                    .setMessage("Bot notified")
                    .addKeyValue("chatId", update.chatId())
                    .addKeyValue("url", update.url())
                    .log();
        } catch (RuntimeException e) {
            log.atWarn()
                    .setMessage("HTTP notification failed, falling back to Kafka")
                    .addKeyValue("topic", kafkaProperties.getTopic())
                    .addKeyValue("chatId", update.chatId())
                    .addKeyValue("url", update.url())
                    .setCause(e)
                    .log();
            kafkaTemplate.send(kafkaProperties.getTopic(), update.url(), update);
        }
    }
}
