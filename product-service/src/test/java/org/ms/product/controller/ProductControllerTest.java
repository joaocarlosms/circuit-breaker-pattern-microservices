package org.ms.product.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.ms.product.client.ReviewClient;
import org.ms.product.dto.Review;
import org.ms.product.exception.ReviewServiceUnavailableException;
import org.ms.product.model.Product;
import org.ms.product.repository.ProductRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:product-test")
class ProductControllerTest {

    private static final String REVIEW_JSON = """
            {"author": "Ana", "rating": 5, "comment": "Great"}""";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ProductRepository repository;

    @MockitoBean
    private ReviewClient reviewClient;

    private MockMvc mvc;
    private Long productId;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        productId = repository.save(new Product("Keyboard", "Mechanical", new BigDecimal("350.00"))).getId();
    }

    @Test
    void productDetailsIncludeReviewsAndAverageRating() throws Exception {
        when(reviewClient.findByProductId(productId)).thenReturn(List.of(review(1, 5), review(2, 4), review(3, 4)));

        mvc.perform(get("/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Keyboard"))
                .andExpect(jsonPath("$.reviewsAvailable").value(true))
                .andExpect(jsonPath("$.reviewCount").value(3))
                .andExpect(jsonPath("$.averageRating").value(4.3))
                .andExpect(jsonPath("$.reviews.length()").value(3));
    }

    @Test
    void productDetailsStillAnswerWhenReviewServiceIsDown() throws Exception {
        when(reviewClient.findByProductId(productId)).thenThrow(unavailable());

        mvc.perform(get("/products/{id}", productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Keyboard"))
                .andExpect(jsonPath("$.reviewsAvailable").value(false))
                .andExpect(jsonPath("$.reviews.length()").value(0));
    }

    @Test
    void addsReviewThroughReviewService() throws Exception {
        when(reviewClient.create(eq(productId), any())).thenReturn(review(9, 5));

        mvc.perform(post("/products/{id}/reviews", productId).contentType(MediaType.APPLICATION_JSON)
                        .content(REVIEW_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9));
    }

    @Test
    void doesNotCallReviewServiceForUnknownProduct() throws Exception {
        mvc.perform(post("/products/{id}/reviews", 99999).contentType(MediaType.APPLICATION_JSON)
                        .content(REVIEW_JSON))
                .andExpect(status().isNotFound());

        verifyNoInteractions(reviewClient);
    }

    @Test
    void addingReviewFailsWith503WhenReviewServiceIsDown() throws Exception {
        when(reviewClient.create(eq(productId), any())).thenThrow(unavailable());

        mvc.perform(post("/products/{id}/reviews", productId).contentType(MediaType.APPLICATION_JSON)
                        .content(REVIEW_JSON))
                .andExpect(status().isServiceUnavailable());
    }

    private Review review(long id, int rating) {
        return new Review(id, productId, "Ana", rating, "ok", Instant.parse("2026-01-01T10:00:00Z"));
    }

    private static ReviewServiceUnavailableException unavailable() {
        return new ReviewServiceUnavailableException(new RuntimeException("connection refused"));
    }
}
