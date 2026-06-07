package backend.academy.linktracker.scrapper.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import backend.academy.linktracker.scrapper.properties.HttpClientProperties;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;

class ReliableHttpExecutorTest {

    @Test
    void shouldRetryRetryableStatusWithConstantBackoff() {
        ReliableHttpExecutor executor = new ReliableHttpExecutor(properties());
        AtomicInteger attempts = new AtomicInteger();
        long startedAt = System.nanoTime();

        String result = executor.execute("retry-test", () -> {
            if (attempts.incrementAndGet() < 3) {
                throw serverError();
            }
            return "ok";
        });

        Duration elapsed = Duration.ofNanos(System.nanoTime() - startedAt);
        assertThat(result).isEqualTo("ok");
        assertThat(attempts).hasValue(3);
        assertThat(elapsed).isGreaterThanOrEqualTo(Duration.ofMillis(100));
    }

    @Test
    void shouldNotRetryNonRetryableStatus() {
        ReliableHttpExecutor executor = new ReliableHttpExecutor(properties());
        AtomicInteger attempts = new AtomicInteger();

        assertThatThrownBy(() -> executor.execute("non-retryable-test", () -> {
                    attempts.incrementAndGet();
                    throw HttpClientErrorException.create(
                            HttpStatus.BAD_REQUEST, "Bad request", HttpHeaders.EMPTY, new byte[0], null);
                }))
                .isInstanceOf(HttpClientErrorException.class);

        assertThat(attempts).hasValue(1);
    }

    @Test
    void shouldOpenCircuitBreakerAndRejectCallsImmediately() {
        HttpClientProperties properties = properties();
        properties.setRetryMaxAttempts(1);
        properties.setCircuitBreakerSlidingWindowSize(2);
        properties.setCircuitBreakerMinimumNumberOfCalls(2);
        properties.setCircuitBreakerFailureRateThreshold(100);
        ReliableHttpExecutor executor = new ReliableHttpExecutor(properties);
        AtomicInteger calls = new AtomicInteger();

        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> executor.execute("open-test", () -> {
                        calls.incrementAndGet();
                        throw serverError();
                    }))
                    .isInstanceOf(HttpServerErrorException.class);
        }

        assertThat(executor.circuitBreakerState("open-test")).isEqualTo(CircuitBreaker.State.OPEN);
        assertThatThrownBy(() -> executor.execute("open-test", () -> {
                    calls.incrementAndGet();
                    return "unexpected";
                }))
                .isInstanceOf(CallNotPermittedException.class);
        assertThat(calls).hasValue(2);
    }

    @Test
    void shouldMoveFromHalfOpenToClosedAfterSuccessfulProbeCalls() {
        HttpClientProperties properties = halfOpenProperties();
        ReliableHttpExecutor executor = new ReliableHttpExecutor(properties);

        openCircuit(executor, "half-open-closed");
        await().atMost(Duration.ofSeconds(2))
                .untilAsserted(() -> assertThat(executor.circuitBreakerState("half-open-closed"))
                        .isEqualTo(CircuitBreaker.State.OPEN));

        await().atMost(Duration.ofSeconds(2)).untilAsserted(() -> {
            executor.execute("half-open-closed", () -> "ok");
            executor.execute("half-open-closed", () -> "ok");
            assertThat(executor.circuitBreakerState("half-open-closed")).isEqualTo(CircuitBreaker.State.CLOSED);
        });
    }

    @Test
    void shouldMoveFromHalfOpenBackToOpenAfterFailedProbeCalls() {
        HttpClientProperties properties = halfOpenProperties();
        ReliableHttpExecutor executor = new ReliableHttpExecutor(properties);

        openCircuit(executor, "half-open-open");

        await().atMost(Duration.ofSeconds(2))
                .untilAsserted(() -> assertThatThrownBy(() -> executor.execute("half-open-open", () -> {
                            throw serverError();
                        }))
                        .isInstanceOf(HttpServerErrorException.class));
        assertThatThrownBy(() -> executor.execute("half-open-open", () -> {
                    throw serverError();
                }))
                .isInstanceOf(HttpServerErrorException.class);

        assertThat(executor.circuitBreakerState("half-open-open")).isEqualTo(CircuitBreaker.State.OPEN);
    }

    private void openCircuit(ReliableHttpExecutor executor, String name) {
        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> executor.execute(name, () -> {
                        throw serverError();
                    }))
                    .isInstanceOf(HttpServerErrorException.class);
        }
    }

    private HttpClientProperties halfOpenProperties() {
        HttpClientProperties properties = properties();
        properties.setRetryMaxAttempts(1);
        properties.setCircuitBreakerSlidingWindowSize(2);
        properties.setCircuitBreakerMinimumNumberOfCalls(2);
        properties.setCircuitBreakerFailureRateThreshold(100);
        properties.setCircuitBreakerPermittedCallsInHalfOpenState(2);
        properties.setCircuitBreakerWaitDurationInOpenState(Duration.ofMillis(100));
        return properties;
    }

    private HttpClientProperties properties() {
        HttpClientProperties properties = new HttpClientProperties();
        properties.setRetryMaxAttempts(3);
        properties.setRetryBackoff(Duration.ofMillis(50));
        properties.setRetryableStatuses(Set.of(500, 502, 503, 504));
        properties.setCircuitBreakerSlidingWindowSize(10);
        properties.setCircuitBreakerMinimumNumberOfCalls(10);
        properties.setCircuitBreakerFailureRateThreshold(100);
        return properties;
    }

    private HttpServerErrorException serverError() {
        return HttpServerErrorException.create(
                HttpStatus.INTERNAL_SERVER_ERROR, "Server error", HttpHeaders.EMPTY, new byte[0], null);
    }
}
