package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.dto.LinkDto;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class LinkRepository {
    private final Map<Long, List<LinkData>> links = new ConcurrentHashMap<>();
    private final Set<Long> registeredChats = ConcurrentHashMap.newKeySet();

    public boolean add(Long chatId, String url, String[] tags) {
        if (!registeredChats.contains(chatId)) {
            return false;
        }

        List<LinkData> chatLinks = links.computeIfAbsent(chatId, _ -> new ArrayList<>());

        if (chatLinks.stream().anyMatch(d -> d.url.equals(url))) {
            return false;
        }

        chatLinks.add(new LinkData(url, tags, System.currentTimeMillis()));
        return true;
    }

    public List<LinkDto> get(Long chatId) {
        List<LinkData> chatLinks = links.get(chatId);
        if (chatLinks == null) {
            return Collections.emptyList();
        }

        return chatLinks.stream()
                .map(d -> new LinkDto(d.url, d.tags, d.lastUpdate))
                .toList();
    }

    public boolean remove(Long chatId, String url) {
        List<LinkData> chatLinks = links.get(chatId);
        if (chatLinks == null) {
            return false;
        }

        return chatLinks.removeIf(d -> d.url.equals(url));
    }

    public void registerChat(Long chatId) {
        registeredChats.add(chatId);
    }

    public boolean unregisterChat(Long chatId) {
        if (!registeredChats.contains(chatId)) {
            return false;
        }

        registeredChats.remove(chatId);
        links.remove(chatId);
        return true;
    }

    public Set<Long> getAllChatIds() {
        return new HashSet<>(registeredChats);
    }

    public void updateLastUpdate(Long chatId, String url, long lastUpdate) {
        List<LinkData> chatLinks = links.get(chatId);
        if (chatLinks == null) {
            return;
        }

        for (LinkData linkData : chatLinks) {
            if (linkData.url.equals(url)) {
                int index = chatLinks.indexOf(linkData);
                chatLinks.set(index, new LinkData(linkData.url, linkData.tags, lastUpdate));
                break;
            }
        }
    }

    private record LinkData(String url, String[] tags, long lastUpdate) {}
}
