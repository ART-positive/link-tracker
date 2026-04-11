package backend.academy.linktracker.scrapper.dto;

public record LinkDto(String url, String[] tags, Long lastUpdate) {}
