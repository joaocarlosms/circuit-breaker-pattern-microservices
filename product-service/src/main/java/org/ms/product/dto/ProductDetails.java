package org.ms.product.dto;

import java.math.BigDecimal;
import java.util.List;

import org.ms.product.model.Product;

/**
 * A product together with its reviews, which come from review-service.
 * When review-service cannot be reached, {@code reviewsAvailable} is false and the review fields are empty.
 */
public record ProductDetails(
        Long id,
        String name,
        String description,
        BigDecimal price,
        boolean reviewsAvailable,
        int reviewCount,
        Double averageRating,
        List<Review> reviews) {

    public static ProductDetails of(Product product, List<Review> reviews) {
        Double average = reviews.isEmpty() ? null
                : Math.round(reviews.stream().mapToInt(Review::rating).average().orElseThrow() * 10) / 10.0;
        return new ProductDetails(product.getId(), product.getName(), product.getDescription(), product.getPrice(),
                true, reviews.size(), average, reviews);
    }

    public static ProductDetails withoutReviews(Product product) {
        return new ProductDetails(product.getId(), product.getName(), product.getDescription(), product.getPrice(),
                false, 0, null, List.of());
    }
}
