package backend.academy.linktracker.scrapper.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.TestcontainersConfiguration;
import backend.academy.linktracker.scrapper.dto.LinkDto;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(
        properties = {"app.message-transport=HTTP", "app.github.token=test-token", "app.stackoverflow.key=test-key"})
@Import(TestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class LinkServiceTest {

    @Autowired
    private LinkService linkService;

    @BeforeEach
    void setUp() {
        linkService.unregisterChat(1L);
        linkService.unregisterChat(2L);
    }

    @Test
    void shouldAddAndGetLink() {
        Long chatId = 1L;
        String url = "https://github.com/user/repo";

        linkService.registerChat(chatId);
        boolean added = linkService.addLink(url, chatId, new String[] {"work"});
        List<LinkDto> links = linkService.getLinks(chatId);

        assertThat(added).isTrue();
        assertThat(links).hasSize(1);
        assertThat(links.getFirst().url()).isEqualTo(url);
    }

    @Test
    void shouldAddAndRemoveLink() {
        Long chatId = 1L;
        String url = "https://github.com/user/repo";

        linkService.registerChat(chatId);
        linkService.addLink(url, chatId, new String[] {});
        boolean removed = linkService.removeLink(url, chatId);
        List<LinkDto> links = linkService.getLinks(chatId);

        assertThat(removed).isTrue();
        assertThat(links).isEmpty();
    }

    @Test
    void shouldFailToRemoveFromNonExistentChat() {
        Long chatId = 999L;
        String url = "https://github.com/user/repo";

        boolean removed = linkService.removeLink(url, chatId);

        assertThat(removed).isFalse();
    }

    @Test
    void shouldFailToAddToNonExistentChat() {
        Long chatId = 2L;
        String url = "https://github.com/user/repo";

        boolean added = linkService.addLink(url, chatId, new String[] {});

        assertThat(added).isFalse();
    }

    @Test
    void shouldFailToAddToDeletedChat() {
        Long chatId = 1L;
        String url = "https://github.com/user/repo";

        linkService.registerChat(chatId);
        linkService.unregisterChat(chatId);
        boolean added = linkService.addLink(url, chatId, new String[] {});

        assertThat(added).isFalse();
    }

    @Test
    void shouldFailToDeleteNonExistentChat() {
        Long chatId = 999L;

        boolean removed = linkService.unregisterChat(chatId);

        assertThat(removed).isFalse();
    }

    @Test
    void shouldRejectDuplicateLink() {
        Long chatId = 1L;
        String url = "https://github.com/user/repo";

        linkService.registerChat(chatId);
        boolean first = linkService.addLink(url, chatId, new String[] {});
        boolean second = linkService.addLink(url, chatId, new String[] {});

        assertThat(first).isTrue();
        assertThat(second).isFalse();
    }
}
