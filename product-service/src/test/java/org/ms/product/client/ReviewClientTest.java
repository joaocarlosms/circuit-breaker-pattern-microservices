package org.ms.product.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.ms.product.dto.CreateReviewRequest;
import org.ms.product.dto.Review;
import org.ms.product.exception.ReviewServiceUnavailableException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ReviewClientTest {

    private MockRestServiceServer server;
    private ReviewClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://reviews");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new ReviewClient(builder.build());
    }

    @Test
    void fetchesReviewsOfAProduct() {
        server.expect(requestTo("http://reviews/reviews?productId=7"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [{"id": 1, "productId": 7, "author": "Ana", "rating": 4, "comment": "Good",
                          "createdAt": "2026-01-01T10:00:00Z"}]""", MediaType.APPLICATION_JSON));

        List<Review> reviews = client.findByProductId(7L);

        assertThat(reviews).singleElement().satisfies(review -> {
            assertThat(review.author()).isEqualTo("Ana");
            assertThat(review.rating()).isEqualTo(4);
            assertThat(review.createdAt()).isNotNull();
        });
        server.verify();
    }

    @Test
    void sendsProductIdWhenCreatingAReview() {
        server.expect(requestTo("http://reviews/reviews"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("""
                        {"productId": 7, "author": "Ana", "rating": 5, "comment": "Great"}"""))
                .andRespond(withSuccess("""
                        {"id": 3, "productId": 7, "author": "Ana", "rating": 5, "comment": "Great",
                         "createdAt": "2026-01-01T10:00:00Z"}""", MediaType.APPLICATION_JSON));

        Review created = client.create(7L, new CreateReviewRequest("Ana", 5, "Great"));

        assertThat(created.id()).isEqualTo(3L);
        server.verify();
    }

    @Test
    void translatesServerErrorsIntoUnavailable() {
        server.expect(requestTo("http://reviews/reviews?productId=7")).andRespond(withServerError());

        assertThatThrownBy(() -> client.findByProductId(7L))
                .isInstanceOf(ReviewServiceUnavailableException.class);
    }
}
