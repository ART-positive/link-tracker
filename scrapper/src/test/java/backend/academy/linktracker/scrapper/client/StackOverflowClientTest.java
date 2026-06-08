package backend.academy.linktracker.scrapper.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.properties.HttpClientProperties;
import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class StackOverflowClientTest {

    @Mock
    private RestTemplate restTemplate;

    @Mock
    private StackoverflowProperties properties;

    private StackOverflowClient stackOverflowClient;

    @BeforeEach
    void setUp() {
        when(properties.getKey()).thenReturn("test-key");
        stackOverflowClient = new StackOverflowClient(
                restTemplate, new ObjectMapper(), properties, new ReliableHttpExecutor(new HttpClientProperties()));
    }

    @Test
    void shouldReturnInstantOnSuccessfulResponse() {
        String jsonResponse = """
                {
                    "items": [
                        {
                            "last_activity_date": 1704067200
                        }
                    ]
                }
                """;
        when(restTemplate.getForObject(anyString(), eq(String.class), eq("12345"), eq("test-key")))
                .thenReturn(jsonResponse);

        Optional<Instant> result =
                stackOverflowClient.fetchLastUpdated("https://stackoverflow.com/questions/12345/title");

        assertThat(result).isPresent();
        assertThat(result.orElseThrow()).isEqualTo(Instant.ofEpochSecond(1704067200));
    }

    @Test
    void shouldReturnEmptyWhenItemsEmpty() {
        String jsonResponse = """
                {
                    "items": []
                }
                """;
        when(restTemplate.getForObject(anyString(), eq(String.class), any(), any()))
                .thenReturn(jsonResponse);

        Optional<Instant> result =
                stackOverflowClient.fetchLastUpdated("https://stackoverflow.com/questions/12345/title");

        assertThat(result).isEmpty();
    }

    @Test
    void shouldReturnEmptyOnApiError() {
        when(restTemplate.getForObject(anyString(), eq(String.class), any(), any()))
                .thenThrow(new RuntimeException("API down"));

        Optional<Instant> result =
                stackOverflowClient.fetchLastUpdated("https://stackoverflow.com/questions/12345/title");

        assertThat(result).isEmpty();
    }

    @Test
    void shouldReturnEmptyOnInvalidUrl() {
        Optional<Instant> result = stackOverflowClient.fetchLastUpdated("not-a-url");
        assertThat(result).isEmpty();
    }

    @Test
    void shouldExtractQuestionIdCorrectly() {
        String jsonResponse = """
                {
                    "items": [
                        {
                            "last_activity_date": 1704067200
                        }
                    ]
                }
                """;
        when(restTemplate.getForObject(anyString(), eq(String.class), eq("12345"), eq("test-key")))
                .thenReturn(jsonResponse);

        Optional<Instant> result =
                stackOverflowClient.fetchLastUpdated("https://stackoverflow.com/questions/12345/some-title");

        assertThat(result).isPresent();
    }
}
