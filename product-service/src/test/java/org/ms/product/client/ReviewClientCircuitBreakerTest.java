package org.ms.product.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicInteger;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.ms.product.exception.ReviewServiceUnavailableException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Runs the real client, with its circuit breaker, against a fake review-service that always fails. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:circuit-breaker-test",
        "resilience4j.circuitbreaker.instances.reviewService.sliding-window-size=4",
        "resilience4j.circuitbreaker.instances.reviewService.minimum-number-of-calls=4",
        "resilience4j.circuitbreaker.instances.reviewService.wait-duration-in-open-state=1m",
        "resilience4j.retry.instances.reviewService.max-attempts=1"})
class ReviewClientCircuitBreakerTest {

    private static final AtomicInteger requestsReceived = new AtomicInteger();
    private static HttpServer failingReviewService;

    @Autowired
    private ReviewClient client;

    @BeforeAll
    static void startFailingReviewService() throws IOException {
        failingReviewService = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        failingReviewService.createContext("/", exchange -> {
            requestsReceived.incrementAndGet();
            exchange.sendResponseHeaders(500, -1);
            exchange.close();
        });
        failingReviewService.start();
    }

    @AfterAll
    static void stopFailingReviewService() {
        failingReviewService.stop(0);
    }

    @DynamicPropertySource
    static void pointClientAtFailingReviewService(DynamicPropertyRegistry registry) {
        registry.add("review-service.base-url",
                () -> "http://localhost:" + failingReviewService.getAddress().getPort());
    }

    @Test
    void stopsCallingReviewServiceAfterRepeatedFailures() {
        for (int call = 1; call <= 4; call++) {
            assertThatThrownBy(() -> client.findByProductId(1L))
                    .isInstanceOf(ReviewServiceUnavailableException.class);
        }
        assertThat(requestsReceived).hasValue(4);

        // The circuit is now open: calls still fail the same way, but no request is sent.
        assertThatThrownBy(() -> client.findByProductId(1L))
                .isInstanceOf(ReviewServiceUnavailableException.class)
                .hasMessageContaining("CircuitBreaker 'reviewService' is OPEN");
        assertThat(requestsReceived).hasValue(4);
    }
}
