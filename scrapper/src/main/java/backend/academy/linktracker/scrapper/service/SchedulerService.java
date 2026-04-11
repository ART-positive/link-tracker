package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.dto.LinkUpdateDto;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class SchedulerService {
    private final LinkRepository linkRepository;
    private final GitHubClient gitHubClient;
    private final StackOverflowClient stackOverflowClient;
    private final RestTemplate restTemplate;

    @Scheduled(fixedRateString = "${app.scheduler.interval:300000}")
    public void checkLinks() {
        log.atInfo()
                .setMessage("Scheduler: starting link check")
                .addKeyValue("event", "scheduler_started")
                .log();

        Set<Long> chatIds = linkRepository.getAllChatIds();

        for (Long chatId : chatIds) {
            List<backend.academy.linktracker.scrapper.dto.LinkDto> links = linkRepository.get(chatId);

            for (var linkData : links) {
                checkLink(chatId, linkData);
            }
        }

        log.atInfo()
                .setMessage("Scheduler: link check completed")
                .addKeyValue("event", "scheduler_completed")
                .addKeyValue("chatIdsCount", chatIds.size())
                .log();
    }

    private void checkLink(Long chatId, backend.academy.linktracker.scrapper.dto.LinkDto linkDto) {
        String url = linkDto.url();
        Instant lastUpdated = Instant.ofEpochMilli(linkDto.lastUpdate());

        log.atDebug()
                .setMessage("Checking link")
                .addKeyValue("chatId", chatId)
                .addKeyValue("url", url)
                .addKeyValue("lastUpdated", lastUpdated)
                .log();

        Optional<Instant> newUpdateOpt = fetchLastUpdated(url);

        if (newUpdateOpt.isPresent() && newUpdateOpt.get().isAfter(lastUpdated)) {
            log.atInfo()
                    .setMessage("Update detected")
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("url", url)
                    .addKeyValue("oldUpdate", lastUpdated)
                    .addKeyValue("newUpdate", newUpdateOpt.get())
                    .log();

            linkRepository.updateLastUpdate(chatId, url, newUpdateOpt.get().toEpochMilli());

            notifyBot(chatId, url, newUpdateOpt.get());
        }
    }

    private Optional<Instant> fetchLastUpdated(String url) {
        try {
            if (url.contains("github.com")) {
                return gitHubClient.fetchLastUpdated(url);
            } else if (url.contains("stackoverflow.com")) {
                return stackOverflowClient.fetchLastUpdated(url);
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

    private void notifyBot(Long chatId, String url, Instant lastUpdate) {
        try {
            LinkUpdateDto update = new LinkUpdateDto(chatId, url, lastUpdate.toEpochMilli());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<LinkUpdateDto> entity = new HttpEntity<>(update, headers);

            restTemplate.postForEntity("http://localhost:8080/updates", entity, Void.class);

            log.atInfo()
                    .setMessage("Bot notified")
                    .addKeyValue("chatId", chatId)
                    .addKeyValue("url", url)
                    .log();

        } catch (Exception e) {
            log.atError()
                    .setMessage("Failed to notify bot")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
        }
    }
}
