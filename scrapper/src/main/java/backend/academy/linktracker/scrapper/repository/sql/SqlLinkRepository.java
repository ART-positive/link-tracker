package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.dto.LinkDto;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "SQL", matchIfMissing = true)
public class SqlLinkRepository implements LinkRepository {
    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public boolean add(Long chatId, String url, String[] tags) {
        if (!chatExists(chatId)) {
            return false;
        }

        try {
            long linkId = findOrCreateLink(url);
            long subscriptionId = createSubscription(chatId, linkId);
            saveTags(subscriptionId, tags);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public List<LinkDto> get(Long chatId) {
        return jdbcTemplate.query(
                """
                SELECT l.url, l.last_update,
                       COALESCE(array_agg(t.name ORDER BY t.name) FILTER (WHERE t.name IS NOT NULL), '{}') AS tags
                FROM subscriptions s
                JOIN links l ON l.id = s.link_id
                LEFT JOIN subscription_tags st ON st.subscription_id = s.id
                LEFT JOIN tags t ON t.id = st.tag_id
                WHERE s.chat_id = ?
                GROUP BY s.id, l.url, l.last_update
                ORDER BY s.id
                """,
                (rs, _) -> new LinkDto(
                        rs.getString("url"),
                        (String[]) rs.getArray("tags").getArray(),
                        rs.getTimestamp("last_update").toInstant().toEpochMilli()),
                chatId);
    }

    @Override
    @Transactional
    public boolean remove(Long chatId, String url) {
        int removed = jdbcTemplate.update("""
                DELETE FROM subscriptions s
                USING links l
                WHERE s.link_id = l.id AND s.chat_id = ? AND l.url = ?
                """, chatId, url);
        removeOrphanLinks();
        return removed > 0;
    }

    @Override
    public void registerChat(Long chatId) {
        jdbcTemplate.update("INSERT INTO chats(id) VALUES (?) ON CONFLICT (id) DO NOTHING", chatId);
    }

    @Override
    @Transactional
    public boolean unregisterChat(Long chatId) {
        int removed = jdbcTemplate.update("DELETE FROM chats WHERE id = ?", chatId);
        removeOrphanLinks();
        return removed > 0;
    }

    @Override
    public Set<Long> getAllChatIds() {
        return new HashSet<>(jdbcTemplate.query("SELECT id FROM chats", (rs, _) -> rs.getLong("id")));
    }

    @Override
    public void updateLastUpdate(Long chatId, String url, long lastUpdate) {
        jdbcTemplate.update("""
                UPDATE links l
                SET last_update = ?
                FROM subscriptions s
                WHERE s.link_id = l.id AND s.chat_id = ? AND l.url = ?
                """, Timestamp.from(Instant.ofEpochMilli(lastUpdate)), chatId, url);
    }

    @Override
    public List<TrackedLink> findTrackedLinks(int page, int size) {
        return jdbcTemplate.query(
                """
                SELECT s.chat_id, l.url, l.last_update,
                       COALESCE(array_agg(t.name ORDER BY t.name) FILTER (WHERE t.name IS NOT NULL), '{}') AS tags
                FROM subscriptions s
                JOIN links l ON l.id = s.link_id
                LEFT JOIN subscription_tags st ON st.subscription_id = s.id
                LEFT JOIN tags t ON t.id = st.tag_id
                GROUP BY s.id, s.chat_id, l.url, l.last_update
                ORDER BY l.last_update, s.id
                LIMIT ? OFFSET ?
                """,
                (rs, _) -> new TrackedLink(
                        rs.getLong("chat_id"),
                        new LinkDto(
                                rs.getString("url"),
                                (String[]) rs.getArray("tags").getArray(),
                                rs.getTimestamp("last_update").toInstant().toEpochMilli())),
                size,
                Math.max(page, 0) * size);
    }

    private boolean chatExists(Long chatId) {
        Boolean exists =
                jdbcTemplate.queryForObject("SELECT EXISTS (SELECT 1 FROM chats WHERE id = ?)", Boolean.class, chatId);
        return Boolean.TRUE.equals(exists);
    }

    private long findOrCreateLink(String url) {
        List<Long> existing =
                jdbcTemplate.query("SELECT id FROM links WHERE url = ?", (rs, _) -> rs.getLong("id"), url);
        if (!existing.isEmpty()) {
            return existing.getFirst();
        }

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                connection -> {
                    PreparedStatement statement =
                            connection.prepareStatement("INSERT INTO links(url) VALUES (?)", new String[] {"id"});
                    statement.setString(1, url);
                    return statement;
                },
                keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    private long createSubscription(Long chatId, long linkId) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(
                connection -> {
                    PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO subscriptions(chat_id, link_id) VALUES (?, ?)", new String[] {"id"});
                    statement.setLong(1, chatId);
                    statement.setLong(2, linkId);
                    return statement;
                },
                keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    private void saveTags(long subscriptionId, String[] tags) {
        if (tags == null) {
            return;
        }

        for (String rawTag : tags) {
            if (rawTag == null || rawTag.isBlank()) {
                continue;
            }
            long tagId = findOrCreateTag(rawTag.trim());
            jdbcTemplate.update(
                    "INSERT INTO subscription_tags(subscription_id, tag_id) VALUES (?, ?) ON CONFLICT DO NOTHING",
                    subscriptionId,
                    tagId);
        }
    }

    private long findOrCreateTag(String tagName) {
        jdbcTemplate.update("INSERT INTO tags(name) VALUES (?) ON CONFLICT (name) DO NOTHING", tagName);
        return jdbcTemplate.queryForObject("SELECT id FROM tags WHERE name = ?", Long.class, tagName);
    }

    private void removeOrphanLinks() {
        jdbcTemplate.update(
                "DELETE FROM links l WHERE NOT EXISTS (SELECT 1 FROM subscriptions s WHERE s.link_id = l.id)");
    }
}
