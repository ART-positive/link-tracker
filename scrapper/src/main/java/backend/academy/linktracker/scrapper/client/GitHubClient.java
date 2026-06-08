package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.dto.UpdateInfo;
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
    private final ReliableHttpExecutor httpExecutor;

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

            ResponseEntity<String> response = httpExecutor.execute(
                    "github",
                    () -> restTemplate.exchange(
                            "https://api.github.com/repos/{owner}/{repo}",
                            HttpMethod.GET,
                            entity,
                            String.class,
                            owner,
                            repo));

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

    public Optional<UpdateInfo> fetchUpdateInfo(String url, Instant since) {
        try {
            RepositoryPath repositoryPath = parseRepositoryPath(url).orElse(null);
            if (repositoryPath == null) {
                return Optional.empty();
            }

            HttpEntity<Void> entity = new HttpEntity<>(githubHeaders());
            ResponseEntity<String> response = httpExecutor.execute(
                    "github",
                    () -> restTemplate.exchange(
                            "https://api.github.com/repos/{owner}/{repo}/issues?state=all&since={since}&sort=created&direction=desc",
                            HttpMethod.GET,
                            entity,
                            String.class,
                            repositoryPath.owner(),
                            repositoryPath.repo(),
                            since.toString()));

            if (response.getBody() == null) {
                return Optional.empty();
            }

            JsonNode items = objectMapper.readTree(response.getBody());
            if (!items.isArray() || items.isEmpty()) {
                return Optional.empty();
            }

            Optional<UpdateInfo> latestUpdate = Optional.empty();
            for (JsonNode item : items) {
                Optional<UpdateInfo> update =
                        toUpdateInfo(item).filter(info -> info.createdAt().isAfter(since));
                if (update.isPresent()) {
                    UpdateInfo currentUpdate = update.orElseThrow();
                    if (latestUpdate.isEmpty()
                            || currentUpdate
                                    .createdAt()
                                    .isAfter(latestUpdate.orElseThrow().createdAt())) {
                        latestUpdate = update;
                    }
                }
            }
            return latestUpdate;
        } catch (Exception e) {
            log.atError()
                    .setMessage("Failed to fetch GitHub updates")
                    .addKeyValue("url", url)
                    .setCause(e)
                    .log();
            return Optional.empty();
        }
    }

    private Optional<UpdateInfo> toUpdateInfo(JsonNode item) {
        String title = item.path("title").asText("GitHub update");
        String author = item.path("user").path("login").asText("unknown");
        String createdAt = item.path("created_at").asText();
        String body = item.path("body").asText("");

        if (createdAt.isBlank()) {
            return Optional.empty();
        }

        return Optional.of(new UpdateInfo(title, author, Instant.parse(createdAt), preview(body)));
    }

    private Optional<RepositoryPath> parseRepositoryPath(String url) {
        String[] parts = url.replace("https://github.com/", "").split("/");
        if (parts.length < 2 || parts[0].isBlank() || parts[1].isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new RepositoryPath(parts[0], parts[1].replace(".git", "")));
    }

    private HttpHeaders githubHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + properties.getToken());
        headers.set("Accept", "application/vnd.github.v3+json");
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private String preview(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String normalized = text.strip();
        return normalized.length() <= 200 ? normalized : normalized.substring(0, 200);
    }

    private record RepositoryPath(String owner, String repo) {}
}
