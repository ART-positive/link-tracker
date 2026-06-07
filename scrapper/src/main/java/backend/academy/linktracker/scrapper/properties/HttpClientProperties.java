package backend.academy.linktracker.scrapper.properties;

import java.time.Duration;
import java.util.Set;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.http-client")
@Getter
@Setter
public class HttpClientProperties {
    private Duration connectTimeout = Duration.ofSeconds(1);
    private Duration readTimeout = Duration.ofSeconds(2);
    private int retryMaxAttempts = 3;
    private Duration retryBackoff = Duration.ofMillis(200);
    private Set<Integer> retryableStatuses = Set.of(500, 502, 503, 504);
    private int circuitBreakerSlidingWindowSize = 10;
    private int circuitBreakerMinimumNumberOfCalls = 5;
    private float circuitBreakerFailureRateThreshold = 50;
    private int circuitBreakerPermittedCallsInHalfOpenState = 3;
    private Duration circuitBreakerWaitDurationInOpenState = Duration.ofSeconds(2);
}
