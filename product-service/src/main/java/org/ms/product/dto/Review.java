package org.ms.product.dto;

import java.time.Instant;

/** A review as returned by review-service. */
public record Review(Long id, Long productId, String author, int rating, String comment, Instant createdAt) {
}
