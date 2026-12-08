package org.ms.product.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class ProductNotFoundException extends ResponseStatusException {

    public ProductNotFoundException(Long id) {
        super(HttpStatus.NOT_FOUND, "Product " + id + " not found");
    }
}
