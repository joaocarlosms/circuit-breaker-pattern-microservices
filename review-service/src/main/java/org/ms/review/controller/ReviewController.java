package org.ms.review.controller;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.ms.review.dto.CreateReviewRequest;
import org.ms.review.model.Review;
import org.ms.review.service.ReviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reviews")
public class ReviewController {

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Review> create(@Valid @RequestBody CreateReviewRequest request) {
        Review review = service.create(request);
        return ResponseEntity.created(URI.create("/reviews/" + review.getId())).body(review);
    }

    @GetMapping
    public List<Review> list(@RequestParam(required = false) Long productId) {
        return service.list(productId);
    }

    @GetMapping("/{id}")
    public Review get(@PathVariable Long id) {
        return service.get(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
