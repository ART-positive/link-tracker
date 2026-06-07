package backend.academy.linktracker.scrapper.dto;

import java.time.Instant;

public record UpdateInfo(String title, String author, Instant createdAt, String preview) {}
