package backend.academy.linktracker.scrapper.repository.orm;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(
        name = "subscriptions",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uq_subscriptions_chat_link",
                        columnNames = {"chat_id", "link_id"}))
public class SubscriptionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chat_id", nullable = false)
    private ChatEntity chat;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "link_id", nullable = false)
    private LinkEntity link;

    @ManyToMany
    @JoinTable(
            name = "subscription_tags",
            joinColumns = @JoinColumn(name = "subscription_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<TagEntity> tags = new HashSet<>();

    protected SubscriptionEntity() {}

    public SubscriptionEntity(ChatEntity chat, LinkEntity link) {
        this.chat = chat;
        this.link = link;
    }

    public ChatEntity chat() {
        return chat;
    }

    public LinkEntity link() {
        return link;
    }

    public Set<TagEntity> tags() {
        return tags;
    }
}
