package backend.academy.linktracker.scrapper.service.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.scrapper.dto.LinkDto;
import backend.academy.linktracker.scrapper.properties.LinkCacheProperties;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.LinkService;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

@Testcontainers(disabledWithoutDocker = true)
class LinkListCacheTest {
    private static final int VALKEY_PORT = 6379;

    @Container
    private static final GenericContainer<?> valkey =
            new GenericContainer<>(DockerImageName.parse("valkey/valkey:8-alpine")).withExposedPorts(VALKEY_PORT);

    private LettuceConnectionFactory connectionFactory;
    private StringRedisTemplate redisTemplate;
    private LinkRepository linkRepository;
    private LinkService linkService;

    @BeforeEach
    void setUp() {
        connectionFactory = new LettuceConnectionFactory(valkey.getHost(), valkey.getMappedPort(VALKEY_PORT));
        connectionFactory.afterPropertiesSet();

        redisTemplate = new StringRedisTemplate(connectionFactory);
        redisTemplate.afterPropertiesSet();
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();

        LinkCacheProperties properties = new LinkCacheProperties();
        properties.setLinksTtl(Duration.ofMillis(300));

        linkRepository = mock(LinkRepository.class);
        LinkListCache cache = new LinkListCache(redisTemplate, new ObjectMapper(), properties);
        linkService = new LinkService(linkRepository, cache);
    }

    @AfterEach
    void tearDown() {
        connectionFactory.destroy();
    }

    @Test
    void shouldCacheLinksAsJsonInValkey() {
        Long chatId = 42L;
        LinkDto link = new LinkDto("https://github.com/user/repo", new String[] {"work"}, 100L);
        when(linkRepository.get(chatId)).thenReturn(List.of(link));

        List<LinkDto> firstResponse = linkService.getLinks(chatId);
        List<LinkDto> secondResponse = linkService.getLinks(chatId);

        assertThat(firstResponse).singleElement().satisfies(cachedLink -> {
            assertThat(cachedLink.url()).isEqualTo(link.url());
            assertThat(cachedLink.tags()).containsExactly(link.tags());
            assertThat(cachedLink.lastUpdate()).isEqualTo(link.lastUpdate());
        });
        assertThat(secondResponse).singleElement().satisfies(cachedLink -> {
            assertThat(cachedLink.url()).isEqualTo(link.url());
            assertThat(cachedLink.tags()).containsExactly(link.tags());
            assertThat(cachedLink.lastUpdate()).isEqualTo(link.lastUpdate());
        });
        assertThat(redisTemplate.opsForValue().get("links:" + chatId)).contains("https://github.com/user/repo");
        verify(linkRepository, times(1)).get(chatId);
    }

    @Test
    void shouldEvictCacheWhenLinksChanged() {
        Long chatId = 42L;
        String url = "https://github.com/user/repo";
        when(linkRepository.get(chatId)).thenReturn(List.of(new LinkDto(url, new String[] {}, 100L)));
        when(linkRepository.add(chatId, "https://github.com/user/another", new String[] {}))
                .thenReturn(true);
        when(linkRepository.remove(chatId, url)).thenReturn(true);

        linkService.getLinks(chatId);
        assertThat(redisTemplate.hasKey("links:" + chatId)).isTrue();

        linkService.addLink("https://github.com/user/another", chatId, new String[] {});
        assertThat(redisTemplate.hasKey("links:" + chatId)).isFalse();

        linkService.getLinks(chatId);
        assertThat(redisTemplate.hasKey("links:" + chatId)).isTrue();

        linkService.removeLink(url, chatId);
        assertThat(redisTemplate.hasKey("links:" + chatId)).isFalse();
    }

    @Test
    void shouldExpireCachedLinksByTtl() {
        Long chatId = 42L;
        when(linkRepository.get(chatId))
                .thenReturn(List.of(new LinkDto("https://stackoverflow.com/questions/1", new String[] {}, 100L)));

        linkService.getLinks(chatId);

        await().atMost(Duration.ofSeconds(2)).untilAsserted(() -> assertThat(redisTemplate.hasKey("links:" + chatId))
                .isFalse());
    }
}
