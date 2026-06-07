package backend.academy.linktracker.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record RawLinkUpdateDto(
        @NotNull Long id,
        Long chatId,
        @NotBlank String url,
        Long lastUpdate,
        @NotBlank String description,
        String author,
        @NotEmpty List<Long> tgChatIds) {}
