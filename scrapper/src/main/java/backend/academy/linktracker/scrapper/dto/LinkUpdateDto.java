package backend.academy.linktracker.scrapper.dto;

public record LinkUpdateDto(Long chatId, String url, Long lastUpdate) {}
