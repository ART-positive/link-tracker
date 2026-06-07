package backend.academy.linktracker.scrapper.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.dto.LinkDto;
import backend.academy.linktracker.scrapper.dto.UpdateInfo;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.notification.MessageSender;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SchedulerServiceTest {

    private LinkRepository linkRepository;
    private GitHubClient gitHubClient;
    private SchedulerService schedulerService;
    private MessageSender messageSender;

    @BeforeEach
    void setUp() {
        linkRepository = Mockito.mock(LinkRepository.class);
        gitHubClient = Mockito.mock(GitHubClient.class);
        messageSender = Mockito.mock(MessageSender.class);
        SchedulerProperties schedulerProperties = new SchedulerProperties();
        schedulerProperties.setBatchSize(100);

        schedulerService = new SchedulerService(linkRepository, gitHubClient, null, messageSender, schedulerProperties);
    }

    @Test
    void shouldCheckAllLinks() {
        Long chatId = 123L;
        String url = "https://github.com/user/repo";
        Instant oldUpdate = Instant.now().minusSeconds(3600);

        Instant newUpdate = Instant.now();
        when(linkRepository.findTrackedLinks(0, 100))
                .thenReturn(List.of(new LinkRepository.TrackedLink(
                        chatId, new LinkDto(url, new String[] {"tag"}, oldUpdate.toEpochMilli()))));
        when(linkRepository.findTrackedLinks(1, 100)).thenReturn(List.of());
        when(gitHubClient.fetchUpdateInfo(eq(url), any()))
                .thenReturn(Optional.of(new UpdateInfo("Issue title", "user", newUpdate, "preview")));

        schedulerService.checkLinks();

        verify(linkRepository, times(1)).findTrackedLinks(0, 100);
        verify(linkRepository, times(1)).updateLastUpdate(eq(chatId), eq(url), anyLong());
    }

    @Test
    void shouldNotNotifyIfNoUpdate() {
        Long chatId = 123L;
        String url = "https://github.com/user/repo";
        Instant now = Instant.now();

        when(linkRepository.findTrackedLinks(0, 100))
                .thenReturn(List.of(
                        new LinkRepository.TrackedLink(chatId, new LinkDto(url, new String[] {}, now.toEpochMilli()))));
        when(linkRepository.findTrackedLinks(1, 100)).thenReturn(List.of());
        when(gitHubClient.fetchUpdateInfo(eq(url), any())).thenReturn(Optional.empty());

        schedulerService.checkLinks();

        verify(linkRepository, never()).updateLastUpdate(any(), any(), anyLong());
    }

    @Test
    void shouldHandleGitHubApiError() {
        Long chatId = 123L;
        String url = "https://github.com/user/repo";

        Instant now = Instant.now();
        when(linkRepository.findTrackedLinks(0, 100))
                .thenReturn(List.of(
                        new LinkRepository.TrackedLink(chatId, new LinkDto(url, new String[] {}, now.toEpochMilli()))));
        when(linkRepository.findTrackedLinks(1, 100)).thenReturn(List.of());
        when(gitHubClient.fetchUpdateInfo(eq(url), any())).thenThrow(new RuntimeException("API Error"));

        schedulerService.checkLinks();

        verify(linkRepository, times(1)).findTrackedLinks(0, 100);
    }
}
