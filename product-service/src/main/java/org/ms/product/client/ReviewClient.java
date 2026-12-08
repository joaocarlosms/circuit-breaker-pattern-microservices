package org.ms.product.client;

import java.util.List;
import java.util.function.Supplier;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;

import org.ms.product.dto.CreateReviewRequest;
import org.ms.product.dto.Review;
import org.ms.product.exception.ReviewServiceUnavailableException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * HTTP client for review-service. This is the only place that knows its API.
 * Resilience is configured in application.yml, under the "reviewService" instances:
 * <ul>
 * <li>circuit breaker: after too many failures it opens and the calls fail at once, without waiting for
 * review-service;</li>
 * <li>retry: a failed read is repeated a few times. It wraps the circuit breaker, so every attempt counts
 * as one call there, and it does not insist while the circuit is open.</li>
 * </ul>
 */
@Component
public class ReviewClient {

    private static final ParameterizedTypeReference<List<Review>> REVIEW_LIST = new ParameterizedTypeReference<>() {
    };

    private static final String RESILIENCE_INSTANCE = "reviewService";

    private final RestClient restClient;

    public ReviewClient(RestClient reviewRestClient) {
        this.restClient = reviewRestClient;
    }

    @Retry(name = RESILIENCE_INSTANCE, fallbackMethod = "findByProductIdWhenOpen")
    @CircuitBreaker(name = RESILIENCE_INSTANCE)
    public List<Review> findByProductId(Long productId) {
        return call(() -> restClient.get()
                .uri(uri -> uri.path("/reviews").queryParam("productId", productId).build())
                .retrieve()
                .body(REVIEW_LIST));
    }

    // No retry here: repeating a POST that timed out could store the same review twice.
    @CircuitBreaker(name = RESILIENCE_INSTANCE, fallbackMethod = "createWhenOpen")
    public Review create(Long productId, CreateReviewRequest request) {
        var payload = new ReviewPayload(productId, request.author(), request.rating(), request.comment());
        return call(() -> restClient.post()
                .uri("/reviews")
                .body(payload)
                .retrieve()
                .body(Review.class));
    }

    // Fallbacks used only while the circuit is open; other exceptions pass through unchanged.

    private List<Review> findByProductIdWhenOpen(Long productId, CallNotPermittedException e) {
        throw new ReviewServiceUnavailableException(e);
    }

    private Review createWhenOpen(Long productId, CreateReviewRequest request, CallNotPermittedException e) {
        throw new ReviewServiceUnavailableException(e);
    }

    private static <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (ResourceAccessException | HttpServerErrorException e) {
            throw new ReviewServiceUnavailableException(e);
        }
    }

    private record ReviewPayload(Long productId, String author, Integer rating, String comment) {
    }
}
