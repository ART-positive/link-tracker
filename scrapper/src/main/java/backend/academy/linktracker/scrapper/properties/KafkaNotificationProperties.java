package backend.academy.linktracker.scrapper.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.kafka")
@Getter
@Setter
public class KafkaNotificationProperties {
    private String topic = "link.raw-updates";
}
