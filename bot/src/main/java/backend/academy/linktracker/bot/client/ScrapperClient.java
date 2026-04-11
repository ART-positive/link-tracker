package backend.academy.linktracker.bot.client;

import java.util.Arrays;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
@Slf4j
public class ScrapperClient {
    private final RestTemplate restTemplate;
    private final String baseUrl;

    public ScrapperClient(RestTemplateBuilder builder) {
        this.restTemplate = builder.build();
        this.baseUrl = "http://localhost:8081";
    }

    public boolean addLink(Long chatId, String link, String[] tags) {
        try {
            restTemplate.postForEntity(baseUrl + "/tg-chat/" + chatId, null, Void.class);

            var request = new AddLinkRequest(link, chatId, tags);
            restTemplate.postForEntity(baseUrl + "/links", request, Void.class);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public LinkDto[] getLinks(Long chatId) {
        return restTemplate.getForObject(baseUrl + "/links?chatId=" + chatId, LinkDto[].class);
    }

    public boolean removeLink(Long chatId, String link) {
        try {
            var request = new RemoveLinkRequest(link, chatId);
            restTemplate.postForEntity(baseUrl + "/links/remove", request, Void.class);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isLinkTracked(Long chatId, String url) {
        try {
            var response = restTemplate.getForEntity(baseUrl + "/links?chatId=" + chatId, LinkDto[].class);

            return Arrays.stream(response.getBody()).anyMatch(link -> link.url().equals(url));

        } catch (Exception e) {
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
