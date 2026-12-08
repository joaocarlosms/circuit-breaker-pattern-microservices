package org.ms.product.service;

import java.util.List;

import org.ms.product.client.ReviewClient;
import org.ms.product.dto.CreateReviewRequest;
import org.ms.product.dto.ProductDetails;
import org.ms.product.dto.ProductRequest;
import org.ms.product.dto.Review;
import org.ms.product.exception.ProductNotFoundException;
import org.ms.product.exception.ReviewServiceUnavailableException;
import org.ms.product.model.Product;
import org.ms.product.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository repository;
    private final ReviewClient reviewClient;

    public ProductService(ProductRepository repository, ReviewClient reviewClient) {
        this.repository = repository;
        this.reviewClient = reviewClient;
    }

    @Transactional
    public Product create(ProductRequest request) {
        return repository.save(new Product(request.name(), request.description(), request.price()));
    }

    public List<Product> list() {
        return repository.findAllByOrderById();
    }

    /** Product plus its reviews. Still answers, without reviews, when review-service is down. */
    public ProductDetails getDetails(Long id) {
        Product product = find(id);
        try {
            return ProductDetails.of(product, reviewClient.findByProductId(id));
        } catch (ReviewServiceUnavailableException e) {
            log.warn("Returning product {} without reviews: {}", id, e.getMessage());
            return ProductDetails.withoutReviews(product);
        }
    }

    @Transactional
    public Product update(Long id, ProductRequest request) {
        Product product = find(id);
        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        return repository.save(product);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    public List<Review> listReviews(Long productId) {
        find(productId);
        return reviewClient.findByProductId(productId);
    }

    /** Checks that the product exists here, then stores the review in review-service. */
    public Review addReview(Long productId, CreateReviewRequest request) {
        find(productId);
        return reviewClient.create(productId, request);
    }

    private Product find(Long id) {
        return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
    }
}
