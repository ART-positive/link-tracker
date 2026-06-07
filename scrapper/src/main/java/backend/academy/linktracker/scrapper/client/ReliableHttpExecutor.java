package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.properties.HttpClientProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;

@Component
@Slf4j
public class ReliableHttpExecutor {
    private final RetryRegistry retryRegistry;
    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final HttpClientProperties properties;

    public ReliableHttpExecutor(HttpClientProperties properties) {
        this.properties = properties;
        this.retryRegistry = RetryRegistry.of(retryConfig(properties));
        this.circuitBreakerRegistry = CircuitBreakerRegistry.of(circuitBreakerConfig(properties));
    }

    public <T> T execute(String serviceName, Supplier<T> supplier) {
        Retry retry = retryRegistry.retry(serviceName);
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(serviceName);

        Supplier<T> decorated =
                CircuitBreaker.decorateSupplier(circuitBreaker, Retry.decorateSupplier(retry, supplier));
        return decorated.get();
    }

    public CircuitBreaker.State circuitBreakerState(String serviceName) {
        return circuitBreakerRegistry.circuitBreaker(serviceName).getState();
    }

    private RetryConfig retryConfig(HttpClientProperties properties) {
        return RetryConfig.custom()
                .maxAttempts(properties.getRetryMaxAttempts())
                .waitDuration(properties.getRetryBackoff())
                .retryOnException(this::isRetryable)
                .build();
    }

    private CircuitBreakerConfig circuitBreakerConfig(HttpClientProperties properties) {
        return CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(properties.getCircuitBreakerSlidingWindowSize())
                .minimumNumberOfCalls(properties.getCircuitBreakerMinimumNumberOfCalls())
                .failureRateThreshold(properties.getCircuitBreakerFailureRateThreshold())
                .permittedNumberOfCallsInHalfOpenState(properties.getCircuitBreakerPermittedCallsInHalfOpenState())
                .waitDurationInOpenState(properties.getCircuitBreakerWaitDurationInOpenState())
                .recordException(throwable -> true)
                .build();
    }

    private boolean isRetryable(Throwable throwable) {
        if (throwable instanceof HttpStatusCodeException statusException) {
            return properties
                    .getRetryableStatuses()
                    .contains(statusException.getStatusCode().value());
        }
        return false;
    }
}
