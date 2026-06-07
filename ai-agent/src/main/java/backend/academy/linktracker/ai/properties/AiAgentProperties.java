package backend.academy.linktracker.ai.properties;

import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ai-agent")
@Getter
@Setter
public class AiAgentProperties {
    private Kafka kafka = new Kafka();
    private Filtering filtering = new Filtering();
    private Summarization summarization = new Summarization();

    @Getter
    @Setter
    public static class Kafka {
        private String rawTopic = "link.raw-updates";
        private String processedTopic = "link.processed-updates";
        private int partitions = 3;
        private int replicas = 3;
    }

    @Getter
    @Setter
    public static class Filtering {
        private List<String> stopWords = List.of("spam", "ads", "promo");
        private List<String> excludedAuthors = List.of("bot-user");
        private int minLength = 20;
    }

    @Getter
    @Setter
    public static class Summarization {
        private int threshold = 500;
    }
}
