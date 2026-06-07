package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import org.springframework.stereotype.Service;

@Service
public class SummarizationService {
    private final AiAgentProperties.Summarization summarization;

    public SummarizationService(AiAgentProperties properties) {
        this.summarization = properties.getSummarization();
    }

    public String summarizeIfNeeded(String description) {
        int threshold = summarization.getThreshold();
        if (description == null || threshold <= 0 || description.length() <= threshold) {
            return description;
        }
        return description.substring(0, threshold) + "...";
    }
}
