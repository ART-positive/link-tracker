package backend.academy.linktracker.scrapper.properties;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.cache")
@Getter
@Setter
public class LinkCacheProperties {
    private Duration linksTtl = Duration.ofMinutes(5);
}
