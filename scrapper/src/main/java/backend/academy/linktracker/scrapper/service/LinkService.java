package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.LinkDto;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.cache.LinkListCache;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LinkService {
    private final LinkRepository linkRepository;
    private final LinkListCache linkListCache;

    public boolean addLink(String url, Long chatId, String[] tags) {
        boolean added = linkRepository.add(chatId, url, tags);
        if (added) {
            linkListCache.evict(chatId);
        }
        return added;
    }

    public List<LinkDto> getLinks(Long chatId) {
        return linkListCache.get(chatId).orElseGet(() -> {
            List<LinkDto> links = linkRepository.get(chatId);
            linkListCache.put(chatId, links);
            return links;
        });
    }

    public boolean removeLink(String url, Long chatId) {
        boolean removed = linkRepository.remove(chatId, url);
        if (removed) {
            linkListCache.evict(chatId);
        }
        return removed;
    }

    public void registerChat(Long chatId) {
        linkRepository.registerChat(chatId);
    }

    public boolean unregisterChat(Long chatId) {
        boolean removed = linkRepository.unregisterChat(chatId);
        if (removed) {
            linkListCache.evict(chatId);
        }
        return removed;
    }
}
