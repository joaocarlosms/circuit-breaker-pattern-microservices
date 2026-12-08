package org.ms.review.service;

import java.time.Instant;
import java.util.List;

import org.ms.review.dto.CreateReviewRequest;
import org.ms.review.exception.ReviewNotFoundException;
import org.ms.review.model.Review;
import org.ms.review.repository.ReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ReviewService {

    private final ReviewRepository repository;

    public ReviewService(ReviewRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Review create(CreateReviewRequest request) {
        return repository.save(new Review(request.productId(), request.author(), request.rating(),
                request.comment(), Instant.now()));
    }

    /** All reviews, or only those of one product when {@code productId} is given. */
    public List<Review> list(Long productId) {
        return productId == null ? repository.findAllByOrderById() : repository.findByProductIdOrderById(productId);
    }

    public Review get(Long id) {
        return repository.findById(id).orElseThrow(() -> new ReviewNotFoundException(id));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(get(id));
    }
}
