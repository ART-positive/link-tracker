package backend.academy.linktracker.scrapper.repository.orm;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "links")
public class LinkEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String url;

    @Column(name = "last_update", nullable = false)
    private Instant lastUpdate = Instant.now();

    protected LinkEntity() {}

    public LinkEntity(String url) {
        this.url = url;
    }

    public Long id() {
        return id;
    }

    public String url() {
        return url;
    }

    public Instant lastUpdate() {
        return lastUpdate;
    }

    public void updateLastUpdate(Instant lastUpdate) {
        this.lastUpdate = lastUpdate;
    }
}
