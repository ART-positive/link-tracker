package backend.academy.linktracker.scrapper.dto;

import java.util.List;

public record LinkUpdateDto(
        Long id, Long chatId, String url, Long lastUpdate, String description, String author, List<Long> tgChatIds) {

    public LinkUpdateDto(Long chatId, String url, Long lastUpdate, String description) {
        this(chatId, chatId, url, lastUpdate, description, null, List.of(chatId));
    }
}
