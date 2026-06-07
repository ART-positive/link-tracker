package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.dto.RawLinkUpdateDto;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class UpdateFilterService {
    private final AiAgentProperties.Filtering filtering;

    public UpdateFilterService(AiAgentProperties properties) {
        this.filtering = properties.getFiltering();
    }

    public boolean shouldProcess(RawLinkUpdateDto update) {
        String description = update.description();
        if (description == null || description.length() < filtering.getMinLength()) {
            return false;
        }
        return !hasExcludedAuthor(update) && !containsStopWord(description);
    }

    private boolean hasExcludedAuthor(RawLinkUpdateDto update) {
        if (update.author() == null || update.author().isBlank()) {
            return false;
        }
        String author = update.author().toLowerCase(Locale.ROOT);
        return filtering.getExcludedAuthors().stream()
                .filter(value -> value != null && !value.isBlank())
                .map(value -> value.toLowerCase(Locale.ROOT))
                .anyMatch(author::equals);
    }

    private boolean containsStopWord(String description) {
        String normalizedDescription = description.toLowerCase(Locale.ROOT);
        return filtering.getStopWords().stream()
                .filter(value -> value != null && !value.isBlank())
                .map(value -> value.toLowerCase(Locale.ROOT))
                .anyMatch(normalizedDescription::contains);
    }
}
