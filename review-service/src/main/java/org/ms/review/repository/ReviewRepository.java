package org.ms.review.repository;

import java.util.List;

import org.ms.review.model.Review;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    List<Review> findAllByOrderById();

    List<Review> findByProductIdOrderById(Long productId);
}
