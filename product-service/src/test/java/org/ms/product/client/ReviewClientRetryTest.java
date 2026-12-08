package org.ms.product.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.ms.product.dto.CreateReviewRequest;
import org.ms.product.exception.ReviewServiceUnavailableException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Runs the real client, with its retry, against a fake review-service that fails a set number of times. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:retry-test",
        "resilience4j.retry.instances.reviewService.wait-duration=10ms",
        // keeps the circuit closed, so only the retry is exercised
        "resilience4j.circuitbreaker.instances.reviewService.minimum-number-of-calls=100",
        "resilience4j.circuitbreaker.instances.reviewService.sliding-window-size=100"})
class ReviewClientRetryTest {

    private static final AtomicInteger requestsReceived = new AtomicInteger();
    private static final AtomicInteger failuresLeft = new AtomicInteger();
    private static HttpServer fakeReviewService;

    @Autowired
    private ReviewClient client;

    @BeforeAll
    static void startFakeReviewService() throws IOException {
        fakeReviewService = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        fakeReviewService.createContext("/", exchange -> {
            requestsReceived.incrementAndGet();
            if (failuresLeft.getAndDecrement() > 0) {
                exchange.sendResponseHeaders(500, -1);
            } else {
                byte[] body = "[]".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
            exchange.close();
        });
        fakeReviewService.start();
    }

    @AfterAll
    static void stopFakeReviewService() {
        fakeReviewService.stop(0);
    }

    @DynamicPropertySource
    static void pointClientAtFakeReviewService(DynamicPropertyRegistry registry) {
        registry.add("review-service.base-url",
                () -> "http://localhost:" + fakeReviewService.getAddress().getPort());
    }

    @BeforeEach
    void resetCounters() {
        requestsReceived.set(0);
    }

    @Test
    void repeatsAFailedReadUntilItSucceeds() {
        failuresLeft.set(2);

        assertThat(client.findByProductId(1L)).isEmpty();
        assertThat(requestsReceived).hasValue(3);
    }

    @Test
    void givesUpAfterThreeAttempts() {
        failuresLeft.set(Integer.MAX_VALUE);

        assertThatThrownBy(() -> client.findByProductId(1L))
                .isInstanceOf(ReviewServiceUnavailableException.class);
        assertThat(requestsReceived).hasValue(3);
    }

    @Test
    void doesNotRepeatTheCreationOfAReview() {
        failuresLeft.set(Integer.MAX_VALUE);

        assertThatThrownBy(() -> client.create(1L, new CreateReviewRequest("Ana", 5, null)))
                .isInstanceOf(ReviewServiceUnavailableException.class);
        assertThat(requestsReceived).hasValue(1);
    }
}
