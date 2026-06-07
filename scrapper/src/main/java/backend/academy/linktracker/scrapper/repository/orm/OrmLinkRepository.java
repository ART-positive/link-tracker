package backend.academy.linktracker.scrapper.repository.orm;

import backend.academy.linktracker.scrapper.dto.LinkDto;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app", name = "access-type", havingValue = "ORM")
public class OrmLinkRepository implements LinkRepository {
    private final OrmChatJpaRepository chatRepository;
    private final OrmLinkJpaRepository linkRepository;
    private final OrmTagJpaRepository tagRepository;
    private final OrmSubscriptionJpaRepository subscriptionRepository;

    @Override
    @Transactional
    public boolean add(Long chatId, String url, String[] tags) {
        return chatRepository
                .findById(chatId)
                .map(chat -> createSubscription(chat, url, tags))
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LinkDto> get(Long chatId) {
        return subscriptionRepository.findByChat_IdOrderById(chatId).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional
    public boolean remove(Long chatId, String url) {
        return subscriptionRepository
                .findByChat_IdAndLink_Url(chatId, url)
                .map(subscription -> {
                    subscriptionRepository.delete(subscription);
                    subscriptionRepository.flush();
                    removeOrphanLink(subscription.link());
                    return true;
                })
                .orElse(false);
    }

    @Override
    public void registerChat(Long chatId) {
        if (!chatRepository.existsById(chatId)) {
            chatRepository.save(new ChatEntity(chatId));
        }
    }

    @Override
    @Transactional
    public boolean unregisterChat(Long chatId) {
        if (!chatRepository.existsById(chatId)) {
            return false;
        }
        List<LinkEntity> chatLinks = subscriptionRepository.findByChat_IdOrderById(chatId).stream()
                .map(SubscriptionEntity::link)
                .toList();
        chatRepository.deleteById(chatId);
        chatRepository.flush();
        chatLinks.forEach(this::removeOrphanLink);
        return true;
    }

    @Override
    public Set<Long> getAllChatIds() {
        Set<Long> ids = new HashSet<>();
        chatRepository.findAll().forEach(chat -> ids.add(chat.id()));
        return ids;
    }

    @Override
    @Transactional
    public void updateLastUpdate(Long chatId, String url, long lastUpdate) {
        subscriptionRepository
                .findByChat_IdAndLink_Url(chatId, url)
                .ifPresent(subscription -> subscription.link().updateLastUpdate(Instant.ofEpochMilli(lastUpdate)));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrackedLink> findTrackedLinks(int page, int size) {
        return subscriptionRepository.findTracked(PageRequest.of(Math.max(page, 0), size)).stream()
                .map(subscription -> new TrackedLink(subscription.chat().id(), toDto(subscription)))
                .toList();
    }

    private boolean createSubscription(ChatEntity chat, String url, String[] tags) {
        try {
            LinkEntity link = linkRepository.findByUrl(url).orElseGet(() -> linkRepository.save(new LinkEntity(url)));
            if (subscriptionRepository.existsByChat_IdAndLink_Id(chat.id(), link.id())) {
                return false;
            }

            SubscriptionEntity subscription = new SubscriptionEntity(chat, link);
            addTags(subscription, tags);
            subscriptionRepository.save(subscription);
            return true;
        } catch (DataIntegrityViolationException e) {
            return false;
        }
    }

    private void addTags(SubscriptionEntity subscription, String[] tags) {
        if (tags == null) {
            return;
        }

        for (String rawTag : tags) {
            if (rawTag == null || rawTag.isBlank()) {
                continue;
            }
            String tagName = rawTag.trim();
            TagEntity tag =
                    tagRepository.findByName(tagName).orElseGet(() -> tagRepository.save(new TagEntity(tagName)));
            subscription.tags().add(tag);
        }
    }

    private LinkDto toDto(SubscriptionEntity subscription) {
        String[] tags =
                subscription.tags().stream().map(TagEntity::name).sorted().toArray(String[]::new);
        return new LinkDto(
                subscription.link().url(),
                tags,
                subscription.link().lastUpdate().toEpochMilli());
    }

    private void removeOrphanLink(LinkEntity link) {
        if (link.id() != null && subscriptionRepository.countByLink_Id(link.id()) == 0) {
            linkRepository.delete(link);
        }
    }
}
