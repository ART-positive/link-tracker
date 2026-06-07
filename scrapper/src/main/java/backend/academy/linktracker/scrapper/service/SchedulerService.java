package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.dto.LinkDto;
import backend.academy.linktracker.scrapper.dto.LinkUpdateDto;
import backend.academy.linktracker.scrapper.dto.UpdateInfo;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.notification.MessageSender;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class SchedulerService {
    private final LinkRepository linkRepository;
    private final GitHubClient gitHubClient;
    private final StackOverflowClient stackOverflowClient;
    private final MessageSender messageSender;
    private final SchedulerProperties schedulerProperties;

    @Scheduled(fixedRateString = "${app.scheduler.interval:1100000}")
    public void checkLinks() {
        log.atInfo()
                .setMessage("Scheduler: starting link check")
                .addKeyValue("event", "scheduler_started")
                .log();

        int page = 0;
        int processed = 0;
        int batchSize = Math.max(1, schedulerProperties.getBatchSize());

        while (true) {
            List<LinkRepository.TrackedLink> batch = linkRepository.findTrackedLinks(page, batchSize);
            if (batch.isEmpty()) {
                break;
            }

            for (LinkRepository.TrackedLink trackedLink : batch) {
                try {
                    checkLink(trackedLink.chatId(), trackedLink.link());
                    processed++;
                } catch (Exception e) {
                    log.atError()
                            .setMessage("Link processing failed")
                            .addKeyValue("chatId", trackedLink.chatId())
                            .addKeyValue("url", trackedLink.link().url())
                            .setCause(e)
                            .log();
                }
            }

            page++;
        }

        log.atInfo()
                .setMessage("Scheduler: link check completed")
                .addKeyValue("event", "scheduler_completed")
                .addKeyValue("processedLinks", processed)
                .log();
    }

    private void checkLink(Long chatId, LinkDto linkDto) {
        String url = linkDto.url();
        Instant lastUpdated = Instant.ofEpochMilli(linkDto.lastUpdate());

        fetchUpdateInfo(url, lastUpdated).ifPresent(updateInfo -> {
            if (!updateInfo.createdAt().isAfter(lastUpdated)) {
                return;
            }

            linkRepository.updateLastUpdate(chatId, url, updateInfo.createdAt().toEpochMilli());
            notifyBot(chatId, url, updateInfo);
        });
    }

    private Optional<UpdateInfo> fetchUpdateInfo(String url, Instant lastUpdated) {
        try {
            if (url.contains("github.com")) {
                return gitHubClient.fetchUpdateInfo(url, lastUpdated);
            } else if (url.contains("stackoverflow.com")) {
                return stackOverflowClient.fetchUpdateInfo(url, lastUpdated);
            }
        } catch (Exception e) {
            log.atError()
                    .setMessage("Failed to fetch link update")
                    .addKeyValue("url", url)
                    .setCause(e)
                    .log();
        }
        return Optional.empty();
    }

    private void notifyBot(Long chatId, String url, UpdateInfo updateInfo) {
        LinkUpdateDto update = new LinkUpdateDto(
                chatId,
                chatId,
                url,
                updateInfo.createdAt().toEpochMilli(),
                formatDescription(updateInfo),
                updateInfo.author(),
                List.of(chatId));
        messageSender.send(update);
    }

    private String formatDescription(UpdateInfo updateInfo) {
        return """
                Тема: %s
                Автор: %s
                Создано: %s
                Превью: %s
                """.formatted(updateInfo.title(), updateInfo.author(), updateInfo.createdAt(), updateInfo.preview())
                .strip();
    }
}
