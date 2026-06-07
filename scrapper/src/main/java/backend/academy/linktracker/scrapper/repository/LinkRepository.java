package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.dto.LinkDto;
import java.util.List;
import java.util.Set;

public interface LinkRepository {
    boolean add(Long chatId, String url, String[] tags);

    List<LinkDto> get(Long chatId);

    boolean remove(Long chatId, String url);

    void registerChat(Long chatId);

    boolean unregisterChat(Long chatId);

    Set<Long> getAllChatIds();

    void updateLastUpdate(Long chatId, String url, long lastUpdate);

    List<TrackedLink> findTrackedLinks(int page, int size);

    record TrackedLink(Long chatId, LinkDto link) {}
}
