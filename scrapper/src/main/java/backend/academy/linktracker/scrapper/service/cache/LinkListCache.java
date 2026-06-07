package backend.academy.linktracker.scrapper.service.cache;

import backend.academy.linktracker.scrapper.dto.LinkDto;
import backend.academy.linktracker.scrapper.properties.LinkCacheProperties;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class LinkListCache {
    private static final String KEY_PREFIX = "links:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final LinkCacheProperties properties;

    public Optional<List<LinkDto>> get(Long chatId) {
        try {
            String json = redisTemplate.opsForValue().get(key(chatId));
            if (json == null) {
                return Optional.empty();
            }

            JavaType type = objectMapper.getTypeFactory().constructCollectionType(List.class, LinkDto.class);
            return Optional.of(objectMapper.readValue(json, type));
        } catch (RuntimeException e) {
            log.atWarn()
                    .setMessage("Failed to read links from cache")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
            return Optional.empty();
        }
    }

    public void put(Long chatId, List<LinkDto> links) {
        try {
            String json = objectMapper.writeValueAsString(links);
            redisTemplate.opsForValue().set(key(chatId), json, properties.getLinksTtl());
        } catch (RuntimeException e) {
            log.atWarn()
                    .setMessage("Failed to write links to cache")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
        }
    }

    public void evict(Long chatId) {
        try {
            redisTemplate.delete(key(chatId));
        } catch (RuntimeException e) {
            log.atWarn()
                    .setMessage("Failed to evict links cache")
                    .addKeyValue("chatId", chatId)
                    .setCause(e)
                    .log();
        }
    }

    private static String key(Long chatId) {
        return KEY_PREFIX + chatId;
    }
}
