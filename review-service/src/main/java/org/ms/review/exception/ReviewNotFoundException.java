package org.ms.review.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class ReviewNotFoundException extends ResponseStatusException {

    public ReviewNotFoundException(Long id) {
        super(HttpStatus.NOT_FOUND, "Review " + id + " not found");
    }
}
