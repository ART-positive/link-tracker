package backend.academy.linktracker.bot.client;

import backend.academy.linktracker.bot.configuration.HttpClientProperties;
import java.util.Arrays;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Component
@Slf4j
public class ScrapperClient {
    private final RestTemplate restTemplate;
    private final String baseUrl;

    public ScrapperClient(RestTemplateBuilder builder, HttpClientProperties properties) {
        this.restTemplate = builder.connectTimeout(properties.getConnectTimeout())
                .readTimeout(properties.getReadTimeout())
                .build();
        this.baseUrl = "http://localhost:8081";
    }

    public boolean addLink(Long chatId, String link, String[] tags) {
        try {
            restTemplate.postForEntity(baseUrl + "/tg-chat/" + chatId, null, Void.class);

            var request = new AddLinkRequest(link, chatId, tags);
            restTemplate.postForEntity(baseUrl + "/links", request, Void.class);
            return true;
        } catch (RestClientException e) {
            log.atWarn()
                    .setMessage("Failed to add tracked link")
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("url", link)
                    .setCause(e)
                    .log();
            return false;
        }
    }

    public LinkDto[] getLinks(Long chatId) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Tg-Chat-Id", chatId.toString());
        return restTemplate
                .exchange(baseUrl + "/links", HttpMethod.GET, new HttpEntity<>(headers), LinkDto[].class)
                .getBody();
    }

    public boolean removeLink(Long chatId, String link) {
        try {
            var request = new RemoveLinkRequest(link, chatId);
            restTemplate.exchange(baseUrl + "/links", HttpMethod.DELETE, new HttpEntity<>(request), Void.class);
            return true;
        } catch (RestClientException e) {
            log.atWarn()
                    .setMessage("Failed to remove tracked link")
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("url", link)
                    .setCause(e)
                    .log();
            return false;
        }
    }

    public boolean isLinkTracked(Long chatId, String url) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Tg-Chat-Id", chatId.toString());
            var response = restTemplate.exchange(
                    baseUrl + "/links", HttpMethod.GET, new HttpEntity<>(headers), LinkDto[].class);

            return Arrays.stream(response.getBody()).anyMatch(link -> link.url().equals(url));

        } catch (RestClientException e) {
            log.atError()
                    .setMessage("Failed to check if link is tracked")
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("url", url)
                    .setCause(e)
                    .log();
            return false;
        }
    }

    public record AddLinkRequest(String url, Long chatId, String[] tags) {}

    public record RemoveLinkRequest(String url, Long chatId) {}

    public record LinkDto(String url, String[] tags, Long lastUpdate) {}
}
