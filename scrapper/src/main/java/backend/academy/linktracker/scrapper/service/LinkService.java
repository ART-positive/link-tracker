package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.dto.LinkDto;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LinkService {
    private final LinkRepository linkRepository;

    public boolean addLink(String url, Long chatId, String[] tags) {
        return linkRepository.add(chatId, url, tags);
    }

    public List<LinkDto> getLinks(Long chatId) {
        return linkRepository.get(chatId);
    }

    public boolean removeLink(String url, Long chatId) {
        return linkRepository.remove(chatId, url);
    }

    public void registerChat(Long chatId) {
        linkRepository.registerChat(chatId);
    }

    public boolean unregisterChat(Long chatId) {
        return linkRepository.unregisterChat(chatId);
    }
}
