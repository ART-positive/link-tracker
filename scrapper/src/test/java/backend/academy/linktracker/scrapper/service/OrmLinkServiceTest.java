package backend.academy.linktracker.scrapper.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.TestcontainersConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(
        properties = {
            "app.access-type=ORM",
            "app.message-transport=HTTP",
            "app.github.token=test-token",
            "app.stackoverflow.key=test-key"
        })
@Import(TestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class OrmLinkServiceTest {

    @Autowired
    private LinkService linkService;

    @BeforeEach
    void setUp() {
        linkService.unregisterChat(10L);
    }

    @Test
    void shouldUseOrmRepositoryForCrudOperations() {
        Long chatId = 10L;
        String url = "https://github.com/user/repo";

        linkService.registerChat(chatId);
        boolean added = linkService.addLink(url, chatId, new String[] {"orm"});
        boolean duplicate = linkService.addLink(url, chatId, new String[] {"orm"});
        var links = linkService.getLinks(chatId);
        boolean removed = linkService.removeLink(url, chatId);

        assertThat(added).isTrue();
        assertThat(duplicate).isFalse();
        assertThat(links).singleElement().satisfies(link -> {
            assertThat(link.url()).isEqualTo(url);
            assertThat(link.tags()).containsExactly("orm");
        });
        assertThat(removed).isTrue();
        assertThat(linkService.getLinks(chatId)).isEmpty();
    }
}
