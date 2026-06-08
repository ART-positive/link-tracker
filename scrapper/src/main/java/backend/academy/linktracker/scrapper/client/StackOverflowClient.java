package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.UpdateInfo;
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
    private final ReliableHttpExecutor httpExecutor;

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

            String response = httpExecutor.execute(
                    "stackoverflow",
                    () -> restTemplate.getForObject(
                            "https://api.stackexchange.com/2.3/questions/{ids}?site=stackoverflow&key={key}",
                            String.class,
                            questionId,
                            properties.getKey()));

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

    public Optional<UpdateInfo> fetchUpdateInfo(String url, Instant since) {
        try {
            String questionId = extractQuestionId(url).orElse(null);
            if (questionId == null) {
                return Optional.empty();
            }

            Optional<UpdateInfo> answer = fetchQuestionEvents(
                    "https://api.stackexchange.com/2.3/questions/{ids}/answers?site=stackoverflow&filter=withbody&sort=creation&order=desc&key={key}",
                    questionId,
                    since,
                    "answer_id");
            Optional<UpdateInfo> comment = fetchQuestionEvents(
                    "https://api.stackexchange.com/2.3/questions/{ids}/comments?site=stackoverflow&filter=withbody&sort=creation&order=desc&key={key}",
                    questionId,
                    since,
                    "comment_id");

            if (answer.isEmpty()) {
                return comment;
            }
            if (comment.isEmpty()) {
                return answer;
            }
            return answer.orElseThrow()
                            .createdAt()
                            .isAfter(comment.orElseThrow().createdAt())
                    ? answer
                    : comment;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Failed to fetch StackOverflow updates")
                    .addKeyValue("url", url)
                    .setCause(e)
                    .log();
            return Optional.empty();
        }
    }

    private Optional<UpdateInfo> fetchQuestionEvents(
            String endpoint, String questionId, Instant since, String titlePrefix) throws Exception {
        String response = httpExecutor.execute(
                "stackoverflow",
                () -> restTemplate.getForObject(endpoint, String.class, questionId, properties.getKey()));
        if (response == null) {
            return Optional.empty();
        }

        JsonNode items = objectMapper.readTree(response).path("items");
        if (!items.isArray() || items.isEmpty()) {
            return Optional.empty();
        }

        Optional<UpdateInfo> latest = Optional.empty();
        for (JsonNode item : items) {
            long created = item.path("creation_date").asLong();
            Instant createdAt = Instant.ofEpochSecond(created);
            if (created == 0 || !createdAt.isAfter(since)) {
                continue;
            }

            UpdateInfo updateInfo = new UpdateInfo(
                    "StackOverflow " + titlePrefix + " "
                            + item.path(titlePrefix).asText(),
                    item.path("owner").path("display_name").asText("unknown"),
                    createdAt,
                    preview(item.path("body").asText("")));
            if (latest.isEmpty()
                    || updateInfo.createdAt().isAfter(latest.orElseThrow().createdAt())) {
                latest = Optional.of(updateInfo);
            }
        }
        return latest;
    }

    private Optional<String> extractQuestionId(String url) {
        String[] parts = url.replace("https://stackoverflow.com/questions/", "").split("/");
        if (parts.length < 1) {
            return Optional.empty();
        }

        String questionId = parts[0].replaceAll("\\D", "");
        return questionId.isBlank() ? Optional.empty() : Optional.of(questionId);
    }

    private String preview(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String normalized = text.strip();
        return normalized.length() <= 200 ? normalized : normalized.substring(0, 200);
    }
}
