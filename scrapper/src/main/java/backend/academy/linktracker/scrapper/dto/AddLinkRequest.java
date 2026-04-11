package backend.academy.linktracker.scrapper.dto;

public record AddLinkRequest(String url, Long chatId, String[] tags) {}
