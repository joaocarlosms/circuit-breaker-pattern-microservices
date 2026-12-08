package org.ms.product.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ReviewServiceUnavailableException.class)
    ProblemDetail reviewServiceUnavailable(ReviewServiceUnavailableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "Reviews are temporarily unavailable, try again later");
    }

    /** review-service refused a request that product-service considered valid. */
    @ExceptionHandler(HttpClientErrorException.class)
    ProblemDetail reviewServiceRejected(HttpClientErrorException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "review-service rejected the request with status " + e.getStatusCode().value());
    }
}
