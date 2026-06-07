package backend.academy.linktracker.bot.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.jetbrains.annotations.NotNull;

public record LinkUpdateDto(
        @NotNull Long chatId,
        @NotBlank String url,
        @NotNull Long lastUpdate,
        String description,
        Long id,
        List<Long> tgChatIds,
        String priority) {

    public LinkUpdateDto(Long chatId, String url, Long lastUpdate, String description) {
        this(chatId, url, lastUpdate, description, chatId, List.of(chatId), "HIGH");
    }
}
