package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class StackOverflowClient {
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final StackoverflowProperties properties;

    public Optional<Instant> fetchLastUpdated(String url) {
        try {
            String[] parts =
                    url.replace("https://stackoverflow.com/questions/", "").split("/");
            if (parts.length < 1) {
                return Optional.empty();
            }
            String questionId = parts[0].replaceAll("\\D", ""); // Только цифры

            log.atInfo()
                    .setMessage("Fetching StackOverflow question info")
                    .addKeyValue("questionId", questionId)
                    .log();

            String response = restTemplate.getForObject(
                    "https://api.stackexchange.com/2.3/questions/{ids}?site=stackoverflow&key={key}",
                    String.class,
                    questionId,
                    properties.getKey());

            if (response == null) {
                return Optional.empty();
            }

            JsonNode json = objectMapper.readTree(response);
            JsonNode items = json.path("items");

            if (!items.isArray() || items.isEmpty()) {
                return Optional.empty();
            }

            JsonNode question = items.get(0);
            long lastActivityDate = question.path("last_activity_date").asLong();

            if (lastActivityDate == 0) {
                return Optional.empty();
            }

            return Optional.of(Instant.ofEpochSecond(lastActivityDate));

        } catch (Exception e) {
            log.atError()
                    .setMessage("Failed to fetch StackOverflow question")
                    .addKeyValue("url", url)
                    .setCause(e)
                    .log();
            return Optional.empty();
        }
    }
}
