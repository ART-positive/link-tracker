package backend.academy.linktracker.scrapper.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.properties.GithubProperties;
import backend.academy.linktracker.scrapper.properties.HttpClientProperties;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.ObjectMapper;

class GitHubClientTest {

    private GitHubClient gitHubClient;
    private RestTemplate restTemplate;

    @BeforeEach
    void setUp() {
        restTemplate = mock(RestTemplate.class);
        GithubProperties properties = mock(GithubProperties.class);
        ObjectMapper objectMapper = new ObjectMapper();

        when(properties.getToken()).thenReturn("test-token");

        gitHubClient = new GitHubClient(
                restTemplate, objectMapper, properties, new ReliableHttpExecutor(new HttpClientProperties()));
    }

    @Test
    void shouldReturnEmptyForInvalidUrl() {
        Optional<Instant> result = gitHubClient.fetchLastUpdated("invalid-url");

        assertThat(result).isEmpty();
    }

    @Test
    void shouldParseGitHubUrl() {
        Optional<Instant> result = gitHubClient.fetchLastUpdated("https://github.com/user/repo");

        assertThat(result).isEmpty();
        verify(restTemplate, times(1)).exchange(anyString(), any(), any(), eq(String.class), eq("user"), eq("repo"));
    }
}
