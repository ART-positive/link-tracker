package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.dto.ProcessedLinkUpdateDto;
import backend.academy.linktracker.ai.dto.RawLinkUpdateDto;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class UpdateProcessingService {
    private static final String DEFAULT_PRIORITY = "HIGH";

    private final UpdateFilterService filterService;
    private final SummarizationService summarizationService;

    public UpdateProcessingService(UpdateFilterService filterService, SummarizationService summarizationService) {
        this.filterService = filterService;
        this.summarizationService = summarizationService;
    }

    public Optional<ProcessedLinkUpdateDto> process(RawLinkUpdateDto update) {
        if (!filterService.shouldProcess(update)) {
            return Optional.empty();
        }

        List<Long> chatIds = update.tgChatIds();
        Long chatId = update.chatId() != null ? update.chatId() : chatIds.getFirst();
        return Optional.of(new ProcessedLinkUpdateDto(
                update.id(),
                chatId,
                update.url(),
                update.lastUpdate(),
                summarizationService.summarizeIfNeeded(update.description()),
                chatIds,
                DEFAULT_PRIORITY));
    }
}
