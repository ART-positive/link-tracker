package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.properties.GithubProperties;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class GitHubClient {
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final GithubProperties properties;

    public Optional<Instant> fetchLastUpdated(String url) {
        try {
            String[] parts = url.replace("https://github.com/", "").split("/");
            if (parts.length < 2) {
                return Optional.empty();
            }
            String owner = parts[0];
            String repo = parts[1].replace(".git", "");

            log.atInfo()
                    .setMessage("Fetching GitHub repo info")
                    .addKeyValue("owner", owner)
                    .addKeyValue("repo", repo)
                    .log();

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Bearer " + properties.getToken());
            headers.set("Accept", "application/vnd.github.v3+json");
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    "https://api.github.com/repos/{owner}/{repo}", HttpMethod.GET, entity, String.class, owner, repo);

            if (response.getBody() == null) {
                return Optional.empty();
            }

            JsonNode json = objectMapper.readTree(response.getBody());
            String updatedAt = json.path("pushed_at").asText();

            if (updatedAt == null || updatedAt.isEmpty()) {
                return Optional.empty();
            }

            return Optional.of(Instant.parse(updatedAt));

        } catch (Exception e) {
            log.atError()
                    .setMessage("Failed to fetch GitHub repo")
                    .addKeyValue("url", url)
                    .setCause(e)
                    .log();
            return Optional.empty();
        }
    }
}
