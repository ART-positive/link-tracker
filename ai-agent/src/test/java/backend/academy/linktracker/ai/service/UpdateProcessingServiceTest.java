package backend.academy.linktracker.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.dto.RawLinkUpdateDto;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UpdateProcessingServiceTest {
    private UpdateProcessingService processingService;

    @BeforeEach
    void setUp() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getFiltering().setStopWords(List.of("spam", "promo"));
        properties.getFiltering().setExcludedAuthors(List.of("bot-user"));
        properties.getFiltering().setMinLength(10);
        properties.getSummarization().setThreshold(20);

        processingService =
                new UpdateProcessingService(new UpdateFilterService(properties), new SummarizationService(properties));
    }

    @Test
    void shouldFilterUpdateByStopWord() {
        var result = processingService.process(update("Useful text with spam inside", "alice"));

        assertThat(result).isEmpty();
    }

    @Test
    void shouldFilterUpdateByExcludedAuthor() {
        var result = processingService.process(update("Useful text without blocked words", "bot-user"));

        assertThat(result).isEmpty();
    }

    @Test
    void shouldFilterUpdateByMinLength() {
        var result = processingService.process(update("short", "alice"));

        assertThat(result).isEmpty();
    }

    @Test
    void shouldPassValidUpdate() {
        var result = processingService.process(update("Useful text without blocked words", "alice"));

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().description()).isEqualTo("Useful text without ...");
    }

    @Test
    void shouldSummarizeLongText() {
        var result = processingService.process(update("1234567890123456789012345", "alice"));

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().description()).isEqualTo("12345678901234567890...");
    }

    @Test
    void shouldKeepShortTextWithoutSummarization() {
        var result = processingService.process(update("123456789012345", "alice"));

        assertThat(result).isPresent();
        assertThat(result.orElseThrow().description()).isEqualTo("123456789012345");
    }

    private RawLinkUpdateDto update(String description, String author) {
        return new RawLinkUpdateDto(
                1L, 100L, "https://github.com/user/repo", 1704067200000L, description, author, List.of(100L));
    }
}
