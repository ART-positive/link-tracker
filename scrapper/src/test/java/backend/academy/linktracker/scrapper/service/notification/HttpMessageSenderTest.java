package backend.academy.linktracker.scrapper.service.notification;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.client.ReliableHttpExecutor;
import backend.academy.linktracker.scrapper.dto.LinkUpdateDto;
import backend.academy.linktracker.scrapper.properties.BotProperties;
import backend.academy.linktracker.scrapper.properties.HttpClientProperties;
import backend.academy.linktracker.scrapper.properties.KafkaNotificationProperties;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

class HttpMessageSenderTest {

    @Test
    void shouldFallbackToKafkaWhenHttpNotificationFails() {
        RestTemplate restTemplate = mock(RestTemplate.class);
        BotProperties botProperties = new BotProperties();
        botProperties.setUpdatesUrl("http://localhost:8080/updates");
        KafkaNotificationProperties kafkaProperties = new KafkaNotificationProperties();
        kafkaProperties.setTopic("link-updates");
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, LinkUpdateDto> kafkaTemplate = mock(KafkaTemplate.class);
        LinkUpdateDto update = new LinkUpdateDto(1L, "https://github.com/user/repo", 100L, "Issue created");

        when(restTemplate.postForEntity(eq(botProperties.getUpdatesUrl()), any(), eq(Void.class)))
                .thenThrow(new ResourceAccessException("Connection refused"));

        HttpClientProperties httpProperties = new HttpClientProperties();
        httpProperties.setRetryMaxAttempts(1);
        HttpMessageSender sender = new HttpMessageSender(
                restTemplate, botProperties, kafkaTemplate, kafkaProperties, new ReliableHttpExecutor(httpProperties));

        sender.send(update);

        verify(kafkaTemplate).send("link-updates", update.url(), update);
    }
}
